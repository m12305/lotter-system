package com.example.lotterysystem.Service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.lotterysystem.Common.Utils.JacksonUtil;
import com.example.lotterysystem.Common.Utils.RedisUtil;
import com.example.lotterysystem.Common.enums.ActivityPrizeLevelEnum;
import com.example.lotterysystem.Common.enums.ActivityPrizeStatusEnum;
import com.example.lotterysystem.Common.enums.ActivityStatusEnum;
import com.example.lotterysystem.Mapper.*;
import com.example.lotterysystem.Service.DrawPrizeService;
import com.example.lotterysystem.dto.request.DrawPrizeRequest;
import com.example.lotterysystem.dto.request.ShowWinningRecordsRequest;
import com.example.lotterysystem.dto.response.ShowWinningRecordsResponse;
import com.example.lotterysystem.entity.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

import static com.example.lotterysystem.Common.Config.DirectRabbitConfig.EXCHANGE_NAME;
import static com.example.lotterysystem.Common.Config.DirectRabbitConfig.ROUTING;

@Service
@Slf4j
public class DrawPrizeServiceImpl implements DrawPrizeService {

    private final String WINNING_RECORDS_PREFIX = "WINNING_RECORDS_";
    private final Long WINNING_RECORDS_TIMEOUT = 60 * 60 * 24 * 2L;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private ActivityMapper activityMapper;
    @Autowired
    private PrizeMapper prizeMapper;
    @Autowired
    private ActivityPrizeMapper activityPrizeMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private WinningRecordMapper winningRecordMapper;

    @Autowired
    private RedisUtil redisUtil;


    @Override
    public void drawPrize(DrawPrizeRequest request) {
        Map<String, String> map = new HashMap<>();
        map.put("messageId", String.valueOf(UUID.randomUUID()));
        map.put("messageData", JacksonUtil.writeValueAsString(request));
        // 发消息: 交换机、绑定的key、消息体
        rabbitTemplate.convertAndSend(EXCHANGE_NAME, ROUTING, map);
        log.info("mq消息发送成功：map={}", JacksonUtil.writeValueAsString(map));
    }

    //校验抽奖的参数
    @Override
    public Boolean checkDrawPrizeParam(DrawPrizeRequest param) {
        ActivityInfo activityDO = activityMapper.selectById(param.getActivityId());
        // 奖品是否存在可以从 activity_prize, 原因是保存activity做了本地事务，保证一致性

        //根据活动Id和奖品Id获取具体的活动奖品信息
        LambdaQueryWrapper<CreatePrizeByActivity> pWrapper = Wrappers.lambdaQuery();
        pWrapper.eq(CreatePrizeByActivity::getActivityId,param.getActivityId());
        pWrapper.eq(CreatePrizeByActivity::getPrizeId,param.getPrizeId());
        CreatePrizeByActivity activityPrizeDO = activityPrizeMapper.selectOne(pWrapper);

        // 活动或奖品是否存在
        if (null == activityDO || null == activityPrizeDO) {
            // throw new ServiceException(ServiceErrorCodeConstants.ACTIVITY_OR_PRIZE_IS_EMPTY);
            log.info("校验抽奖请求失败");
            return false;
        }

        // 活动是否有效
        if (activityDO.getStatus()
                .equalsIgnoreCase(ActivityStatusEnum.COMPLETED.name())) {
            // throw new ServiceException(ServiceErrorCodeConstants.ACTIVITY_COMPLETED);
            log.info("校验抽奖请求失败");
            return false;
        }

        // 奖品是否有效
        if (activityPrizeDO.getStatus()
                .equalsIgnoreCase(ActivityPrizeStatusEnum.COMPLETED.name())) {
            // throw new ServiceException(ServiceErrorCodeConstants.ACTIVITY_PRIZE_COMPLETED);
            log.info("校验抽奖请求失败");
            return false;
        }

        // 中奖者人数是否和设置奖品数量一致 3 2
        if (activityPrizeDO.getPrizeAmount() != param.getWinnerList().size()) {
            // throw new ServiceException(ServiceErrorCodeConstants.WINNER_PRIZE_AMOUNT_ERROR);
            log.info("校验抽奖请求失败");
            return false;
        }
        return true;
    }

    @Override
    public List<WinningRecordInfo> saveWinnerRecords(DrawPrizeRequest request) {

        //获取 活动信息（id+name）、奖品信息(id+name+等级)、人员信息（id+name+email+phoneNumber）、中奖时间
        ActivityInfo activityInfo = activityMapper.selectById(request.getActivityId());

        PrizeInfo prizeInfo = prizeMapper.selectById(request.getPrizeId());

        LambdaQueryWrapper<CreatePrizeByActivity> apW = new LambdaQueryWrapper<>();
        apW.eq(CreatePrizeByActivity::getActivityId,request.getActivityId());
        apW.eq(CreatePrizeByActivity::getPrizeId,request.getPrizeId());
        CreatePrizeByActivity createPrizeByActivity = activityPrizeMapper.selectOne(apW);

        List<Long> winnerIdList = request.getWinnerList().stream()
                .map(DrawPrizeRequest.Winner::getUserId).toList();
        List<UserInfo> winnerInfoList = userMapper.selectBatchIds(winnerIdList);

        //构造WinningRecordInfo
        List<WinningRecordInfo> winningRecordInfoList = winnerInfoList.stream()
                .map(wRIL ->{
                    WinningRecordInfo winningRecordDO = new WinningRecordInfo();
                    winningRecordDO.setActivityId(activityInfo.getId());
                    winningRecordDO.setActivityName(activityInfo.getActivityName());
                    winningRecordDO.setPrizeId(prizeInfo.getId());
                    winningRecordDO.setPrizeName(prizeInfo.getName());
                    winningRecordDO.setPrizeTier(createPrizeByActivity.getPrizeTiers());
                    winningRecordDO.setWinnerId(wRIL.getId());
                    winningRecordDO.setWinnerName(wRIL.getUserName());
                    winningRecordDO.setWinnerEmail(wRIL.getEmail());
                    winningRecordDO.setWinnerPhoneNumber(wRIL.getPhoneNumber());
                    winningRecordDO.setWinningTime(request.getWinningTime());
                    return winningRecordDO;
                }).toList();

        //存到中奖记录数据库
        winningRecordMapper.batchInsert(winningRecordInfoList);

        //缓存中奖信息
        // 1、缓存奖品维度中奖记录(WinningRecord_activityId_prizeId, winningRecordDOList（奖品维度的中奖名单）)
        cacheWinningRecords(request.getActivityId() + "_" + request.getPrizeId(),
                winningRecordInfoList,
                WINNING_RECORDS_TIMEOUT);

        // 2、缓存活动维度中奖记录(WinningRecord_activityId, winningRecordDOList(活动维度的中奖名单))
        // 当活动已完成再去存放活动维度中奖记录
        if (activityInfo.getStatus()
                .equalsIgnoreCase(ActivityStatusEnum.COMPLETED.name())) {
            // 查询活动维度的全量中奖记录
            LambdaQueryWrapper<WinningRecordInfo> wriW = new LambdaQueryWrapper<>();
            wriW.eq(WinningRecordInfo::getActivityId,request.getActivityId());
            List<WinningRecordInfo> allList = winningRecordMapper.selectList(wriW);

            cacheWinningRecords(String.valueOf(request.getActivityId()),
                    allList,
                    WINNING_RECORDS_TIMEOUT);
        }
        return winningRecordInfoList;
    }

    @Override
    public void deleteRecords(Long activityId, Long prizeId) {
        if (null == activityId) {
            log.warn("要删除中奖记录相关的活动id为空！");
            return;
        }
        // 删除数据表
        LambdaQueryWrapper<WinningRecordInfo> wriW = new LambdaQueryWrapper<>();
        wriW.eq(WinningRecordInfo::getActivityId,activityId);
        wriW.eq(WinningRecordInfo::getPrizeId,prizeId);
        winningRecordMapper.delete(wriW);

        // 删除缓存（奖品维度、活动维度）
        if (null != prizeId) {
            deleteWinningRecords(activityId + "_" + prizeId);
        }
        // 无论是否传递了prizeId，都需要删除活动维度的中奖记录缓存：
        // 如果传递了prizeId, 证明奖品未抽奖，必须删除活动维度的缓存记录
        // 如果没有传递prizeId，就只是删除活动维度的信息
        deleteWinningRecords(String.valueOf(activityId));
    }

    @Override
    public List<ShowWinningRecordsResponse> getRecords(ShowWinningRecordsRequest param) {
        // 查询redis: 奖品、活动 拿到key
        String key = null == param.getPrizeId()
                ? String.valueOf(param.getActivityId())
                : param.getActivityId() + "_" + param.getPrizeId();

        List<WinningRecordInfo> winningRecordDOList = getWinningRecords(key);
        if (!CollectionUtils.isEmpty(winningRecordDOList)) {

            return convertToWinningRecordDTOList(winningRecordDOList);
        }
        // 如果redis不存在，查库
        LambdaQueryWrapper<WinningRecordInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WinningRecordInfo::getActivityId,param.getActivityId());
        if (!(null==param.getPrizeId())){
            wrapper.eq(WinningRecordInfo::getPrizeId,param.getPrizeId());
        }
        winningRecordDOList = winningRecordMapper.selectList(wrapper);

        // 存放记录到redis
        if (CollectionUtils.isEmpty(winningRecordDOList)) {
            log.info("查询的中奖记录为空！param:{}",
                    JacksonUtil.writeValueAsString(param));
            return Arrays.asList();
        }

        cacheWinningRecords(key, winningRecordDOList, WINNING_RECORDS_TIMEOUT);

        return convertToWinningRecordDTOList(winningRecordDOList);

    }

    private List<ShowWinningRecordsResponse> convertToWinningRecordDTOList(
            List<WinningRecordInfo> winningRecordDOList) {
        if (CollectionUtils.isEmpty(winningRecordDOList)) {
            return Arrays.asList();
        }
        return winningRecordDOList.stream()
                .map(winningRecordDO -> {
                    ShowWinningRecordsResponse winningRecordDTO = new ShowWinningRecordsResponse();
                    winningRecordDTO.setWinnerId(winningRecordDO.getWinnerId());
                    winningRecordDTO.setWinnerName(winningRecordDO.getWinnerName());
                    winningRecordDTO.setPrizeName(winningRecordDO.getPrizeName());
                    winningRecordDTO.setPrizeTier(winningRecordDO.getPrizeTier());
                    winningRecordDTO.setWinningTime(winningRecordDO.getWinningTime());
                    return winningRecordDTO;
                }).collect(Collectors.toList());
    }


    /**
     * 缓存中奖记录
     *
     * @param key
     * @param winningRecordDOList
     * @param time
     */
    private void cacheWinningRecords(String key,
                                     List<WinningRecordInfo> winningRecordDOList,
                                     Long time) {
        String str = "";
        try {
            if (!StringUtils.hasText(key)
                    || CollectionUtils.isEmpty(winningRecordDOList)) {
                log.warn("要缓存的内容为空！key:{}, value:{}",
                        key, JacksonUtil.writeValueAsString(winningRecordDOList));
                return;
            }

            str = JacksonUtil.writeValueAsString(winningRecordDOList);
            redisUtil.set(WINNING_RECORDS_PREFIX + key,
                    str,
                    time);
        } catch (Exception e) {
            log.error("缓存中奖记录异常！key:{}, value:{}", WINNING_RECORDS_PREFIX + key, str);
        }

    }

    /**
     * 从缓存中获取中奖记录
     *
     * @param key
     * @return
     */
    private List<WinningRecordInfo> getWinningRecords(String key) {
        try {
            if (!StringUtils.hasText(key)) {
                log.warn("要从缓存中查询中奖记录的key为空！");
                return Arrays.asList();
            }
            String str = redisUtil.get(WINNING_RECORDS_PREFIX + key);
            if (!StringUtils.hasText(str)) {
                return Arrays.asList();
            }

            return JacksonUtil.readListValue(str, WinningRecordInfo.class);
        } catch (Exception e) {
            log.error("从缓存中查询中奖记录异常！key:{}", WINNING_RECORDS_PREFIX + key);
            return Arrays.asList();
        }
    }

    /**
     * 从缓存中删除中奖记录
     *
     * @param key
     */
    private void deleteWinningRecords(String key) {
        try {
            if (redisUtil.hasKey(WINNING_RECORDS_PREFIX + key)) {
                // 存在再删除
                redisUtil.del(WINNING_RECORDS_PREFIX + key);
            }
        } catch (Exception e) {
            log.error("删除中奖记录缓存异常，key:{}", key);
        }
    }


}
