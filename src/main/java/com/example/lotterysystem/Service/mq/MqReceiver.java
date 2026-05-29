package com.example.lotterysystem.Service.mq;


import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.lotterysystem.Common.Exception.ServiceException;
import com.example.lotterysystem.Common.Utils.EncryptUtil;
import com.example.lotterysystem.Common.Utils.JacksonUtil;
import com.example.lotterysystem.Common.Utils.MailUtil;
import com.example.lotterysystem.Common.Utils.SMSUtil;
import com.example.lotterysystem.Common.enums.ActivityPrizeStatusEnum;
import com.example.lotterysystem.Common.enums.ActivityStatusEnum;
import com.example.lotterysystem.Common.enums.ActivityUserStatusEnum;
import com.example.lotterysystem.Mapper.ActivityPrizeMapper;
import com.example.lotterysystem.Mapper.WinningRecordMapper;
import com.example.lotterysystem.Service.activityStatusHandler.impl.ActivityStatusManagerImpl;
import com.example.lotterysystem.Service.impl.DrawPrizeServiceImpl;
import com.example.lotterysystem.dto.request.DrawPrizeRequest;
import com.example.lotterysystem.entity.ConvertActivityStatusInfo;
import com.example.lotterysystem.entity.CreatePrizeByActivity;
import com.example.lotterysystem.entity.WinningRecordInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitHandler;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.example.lotterysystem.Common.Config.DirectRabbitConfig.QUEUE_NAME;

@Component
@Slf4j
@RabbitListener(queues = QUEUE_NAME)
public class MqReceiver {

    @Autowired
    private DrawPrizeServiceImpl drawPrizeService;
    @Autowired
    private ActivityStatusManagerImpl activityStatusManager;
    @Autowired
    private ActivityPrizeMapper activityPrizeMapper;
    @Autowired
    private WinningRecordMapper winningRecordMapper;
    @Autowired
    private SMSUtil smsUtil;
    @Autowired
    private MailUtil mailUtil;
    @Autowired
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;



    @RabbitHandler
    public void process(Map<String, String> message) throws Exception {
        // 成功接收到队列中的消息
        log.info("MQ成功接收到消息，message:{}",
                JacksonUtil.writeValueAsString(message));
        String paramString = message.get("messageData");
        DrawPrizeRequest param = JacksonUtil.readValue(paramString, DrawPrizeRequest.class);
        // 处理抽奖的流程
        try {
            // 校验抽奖请求是否有效
            // 1、有可能前端发起两个一样的抽奖请求，对于param来说也是一样的两个请求
            // 2、param：最后一个奖项-》
            //      处理param1：活动完成、奖品完成
            //      处理param2: 回滚活动、奖品状态
            if (!drawPrizeService.checkDrawPrizeParam(param)) {
                return;
            }
            // 状态转换处理
            statusConvert(param);

            // 保存中奖者名单
            List<WinningRecordInfo> winningRecordDOList = drawPrizeService.saveWinnerRecords(param);

            // 通知中奖者（邮箱、短信）
            // 抽奖之后的后续流程，异步（并发）处理
            asyncExecute(winningRecordDOList);

        } catch (ServiceException e) {
            log.error("处理 MQ 消息异常！{}:{}", e.getCode(), e.getMessage(), e);
            // 需要保证事务一致性（回滚）
            rollback(param);
            // 抛出异常: 消息重试（解决异常：代码bug、网络问题、服务问题）
            throw e;
        } catch (Exception e) {
            log.error("处理 MQ 消息异常！", e);
            // 需要保证事务一致性（回滚）
            rollback(param);
            // 抛出异常
            throw e;
        }
    }

    /**
     * 处理抽奖异常的回滚行为：恢复处理请求之前的库表状态
     *
     * @param param
     */
    private void rollback(DrawPrizeRequest param) {
        // 1、回滚状态：活动、奖品、人员
        // 状态是否需要回滚
        if (!statusNeedRollback(param)) {
            // 不需要：return
            return;
        }
        // 需要回滚: 回滚
        rollbackStatus(param);
        // 2、回滚中奖者名单
        // 是否需要回滚
        if (!winnerNeedRollback(param)) {
            // 不需要：return
            return;
        }
        // 需要: 回滚
        rollbackWinner(param);
    }

    /**
     * 回滚中奖记录：删除奖品下的中奖者
     *
     * @param param
     */
    private void rollbackWinner(DrawPrizeRequest param) {
        drawPrizeService.deleteRecords(param.getActivityId(), param.getPrizeId());
    }

    private boolean winnerNeedRollback(DrawPrizeRequest param) {
        // 判断活动中的奖品是否存在中奖者
        LambdaQueryWrapper<WinningRecordInfo> wriW = new LambdaQueryWrapper<>();
        wriW.eq(WinningRecordInfo::getActivityId,param.getActivityId());
        wriW.eq(WinningRecordInfo::getPrizeId,param.getPrizeId());
        int count = winningRecordMapper.selectList(wriW).size();
        return count > 0;
    }


    /**
     * 恢复相关状态
     *
     * @param param
     */
    private void rollbackStatus(DrawPrizeRequest param) {
        // 涉及状态的恢复，使用 ActivityStatusManager
        ConvertActivityStatusInfo convertActivityStatusDTO = new ConvertActivityStatusInfo();
        convertActivityStatusDTO.setActivityId(param.getActivityId());
        convertActivityStatusDTO.setTargetActivityStatus(ActivityStatusEnum.RUNNING.name());
        convertActivityStatusDTO.setPrizeId(param.getPrizeId());
        convertActivityStatusDTO.setTargetPrizeStatus(ActivityPrizeStatusEnum.INIT.name());
        convertActivityStatusDTO.setUserIds(
                param.getWinnerList().stream()
                        .map(DrawPrizeRequest.Winner::getUserId)
                        .collect(Collectors.toList())
        );
        convertActivityStatusDTO.setTargetUserStatus(ActivityUserStatusEnum.INIT.name());
        activityStatusManager.rollbackHandlerEvent(convertActivityStatusDTO);

    }

    private boolean statusNeedRollback(DrawPrizeRequest param) {
        // 判断活动+奖品+人员表相关状态是否已经扭转（正常思路）
        // 扭转状态时，保证了事务一致性，要么都扭转了，要么都没扭转（不包含活动）：
        // 因此，只用判断人员/奖品是否扭转过，就能判断出状态是否全部扭转
        // 不能判断活动是否已经扭转
        // 结论：判断奖品状态是否扭转，就能判断出全部状态是否扭转
        LambdaQueryWrapper<CreatePrizeByActivity> pW = new LambdaQueryWrapper<>();
        pW.eq(CreatePrizeByActivity::getActivityId,param.getActivityId());
        pW.eq(CreatePrizeByActivity::getPrizeId,param.getPrizeId());
        CreatePrizeByActivity activityPrizeDO = activityPrizeMapper.selectOne(pW);

        // 已经扭转了，需要回滚
        return activityPrizeDO.getStatus()
                .equalsIgnoreCase(ActivityPrizeStatusEnum.COMPLETED.name());
    }



    /**
     * 并发处理抽奖后续流程
     *
     * @param winningRecordDOList
     */
    private void asyncExecute(List<WinningRecordInfo> winningRecordDOList) {
        // 通过线程池 threadPoolTaskExecutor
        // 扩展：加入策略模式或者其他设计模式来完成后续的异步操作
        // 短信通知
        threadPoolTaskExecutor.execute(()->sendMessage(winningRecordDOList));
        // 邮件通知
        threadPoolTaskExecutor.execute(()->sendMail(winningRecordDOList));
    }

    /**
     * 发邮件
     *
     * @param winningRecordDOList
     */
    private void sendMail(List<WinningRecordInfo> winningRecordDOList) {
        if (CollectionUtils.isEmpty(winningRecordDOList)) {
            log.info("中奖列表为空，不用发邮件！");
            return;
        }
        for (WinningRecordInfo winningRecordDO : winningRecordDOList) {
            // Hi,胡一博。恭喜你在抽奖活动活动中获得二等奖:吹风机。获奖奖时间为18:18:44,请尽快领取您的奖励
            String context = "Hi，" + winningRecordDO.getWinnerName() + "。恭喜你在"
                    + winningRecordDO.getActivityName() + "活动中获得"
                    + winningRecordDO.getPrizeTier()
                    + "：" + winningRecordDO.getPrizeName() + "。获奖时间为"
                    + DateUtil.formatTime(winningRecordDO.getWinningTime()) + "，请尽快领 取您的奖励！";
            mailUtil.sendSampleMail(EncryptUtil.decoderPhoneNumberOrEmail(winningRecordDO.getWinnerEmail()),
                    "中奖通知", context);
        }
    }

    /**
     * 发短信
     *
     * @param winningRecordDOList
     */
    private void sendMessage(List<WinningRecordInfo> winningRecordDOList) {
        if (CollectionUtils.isEmpty(winningRecordDOList)) {
            log.info("中奖列表为空，不用发短信！");
            return;
        }
        for (WinningRecordInfo winningRecordDO : winningRecordDOList) {
            Map<String, String> map = new HashMap<>();
            map.put("name", winningRecordDO.getWinnerName());
            map.put("activityName", winningRecordDO.getActivityName());
            map.put("prizeTiers", winningRecordDO.getPrizeTier());
            map.put("prizeName", winningRecordDO.getPrizeName());
            map.put("winningTime", DateUtil.formatTime(winningRecordDO.getWinningTime()));
            smsUtil.sendMessage("SMS_465985911",
                    EncryptUtil.decoderPhoneNumberOrEmail(winningRecordDO.getWinnerPhoneNumber()),
                    JacksonUtil.writeValueAsString(map));
        }
    }


    /**
     * 状态转换
     *
     * @param param
     */
    private void statusConvert(DrawPrizeRequest param) {
        ConvertActivityStatusInfo convertActivityStatusDTO = new ConvertActivityStatusInfo();
        //提前定义好要转换的状态，通过后续代码判断需不需要转换
        //目标活动状态
        convertActivityStatusDTO.setActivityId(param.getActivityId());
        convertActivityStatusDTO.setTargetActivityStatus(ActivityStatusEnum.COMPLETED.name());

        //活动关联的奖品状态
        convertActivityStatusDTO.setPrizeId(param.getPrizeId());
        convertActivityStatusDTO.setTargetPrizeStatus(ActivityPrizeStatusEnum.COMPLETED.name());

        //活动关联人员状态
        convertActivityStatusDTO.setUserIds(
                param.getWinnerList().stream()
                        .map(DrawPrizeRequest.Winner::getUserId)
                        .collect(Collectors.toList())
        );
        convertActivityStatusDTO.setTargetUserStatus(ActivityUserStatusEnum.COMPLETED.name());

        //处理状态转换
        activityStatusManager.handlerEvent(convertActivityStatusDTO);
    }

    //    private void statusConvert(DrawPrizeParam param) {
//
//        // 问题：
//        // 1、活动状态扭转有依赖性，导致代码维护性差
//        // 2、状态扭转条件可能会扩展，当前写法，扩展性差，维护性差
//        // 3、代码的灵活性、扩展性、维护性极差
//        // 解决方案：设计模式（责任链设计模式、策略模式）
//
//        // 活动: RUNNING-->COMPLETED ??  全部奖品抽完之后才改变状态
//        // 奖品：INIT-->COMPLETED
//        // 人员列表: INIT-->COMPLETED
//
//        // 1 扭转奖品状态
//        // 查询活动关联的奖品信息
//        // 条件判断是否符合扭转奖品状态：判断当前状态是否 不是COMPLETED，如果不是，要扭转
//        // 才去扭转
//
//        // 2 扭转人员状态
//        // 查询活动关联的人员信息
//        // 条件判断是否符合扭转人员状态：判断当前状态是否 不是COMPLETED，如果不是，要扭转
//        // 才去扭转
//
//        // 4、扭转xxx状态
//
//        // 3 扭转活动状态（必须再扭转奖品状态之后完成）
//        // 查询活动信息
//        // 条件判断是否符合扭转活动状态：才改变状态
//        //      判断当前状态是否 不是COMPLETED，如果不是，
//        //      且全部奖品抽完之后，
//        //      （且xxx状态扭转）
//        // 才去扭转
//
//        // 4 更新活动完整信息缓存
//
//    }




}
