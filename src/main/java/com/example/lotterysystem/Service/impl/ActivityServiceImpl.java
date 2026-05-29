package com.example.lotterysystem.Service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.lotterysystem.Common.Exception.ServiceException;
import com.example.lotterysystem.Common.Utils.JacksonUtil;
import com.example.lotterysystem.Common.Utils.RedisUtil;
import com.example.lotterysystem.Common.enums.ActivityPrizeLevelEnum;
import com.example.lotterysystem.Common.enums.ActivityPrizeStatusEnum;
import com.example.lotterysystem.Common.enums.ActivityStatusEnum;
import com.example.lotterysystem.Common.enums.ActivityUserStatusEnum;
import com.example.lotterysystem.Mapper.*;
import com.example.lotterysystem.Service.ActivityService;
import com.example.lotterysystem.dto.request.CreateActivityRequest;
import com.example.lotterysystem.dto.response.CreateActivityResponse;
import com.example.lotterysystem.dto.response.FindActivityListResponse;
import com.example.lotterysystem.entity.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Slf4j
public class ActivityServiceImpl implements ActivityService {

    /**
     * 活动缓存前置，为了区分业务
     */
    private final String ACTIVITY_PREFIX = "ACTIVITY_";
    /**
     * 活动缓存过期时间
     */
    private final Long ACTIVITY_TIMEOUT = 60 * 60 * 24 * 3L;

    @Autowired
    private ActivityMapper activityMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private PrizeMapper prizeMapper;
    @Autowired
    private ActivityUserMapper activityUserMapper;
    @Autowired
    private ActivityPrizeMapper activityPrizeMapper;
    @Autowired
    private RedisUtil redisUtil;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CreateActivityResponse createActivity(CreateActivityRequest request) {

        // 校验活动信息是否正确
        checkActivityInfo(request);

        // 保存活动信息
        ActivityInfo activityInfo = new ActivityInfo();
        activityInfo.setActivityName(request.getActivityName());
        activityInfo.setDescription(request.getDescription());
        activityInfo.setStatus(ActivityStatusEnum.RUNNING.name());
        activityMapper.insert(activityInfo);
        Long activityId = activityInfo.getId();


        // 保存活动关联的奖品信息
        List<CreatePrizeByActivity> prizeParams = request.getActivityPrizeList();
        //把活动Id和奖品状态插入
        for (CreatePrizeByActivity prizeParam : prizeParams) {
            prizeParam.setActivityId(activityId);
            prizeParam.setStatus(ActivityPrizeStatusEnum.INIT.name());
        }
        //表批量存储
        activityPrizeMapper.batchInsert(prizeParams);


        // 保存活动关联的人员信息
        List<CreateUserByActivity> userParams = request.getActivityUserList();
        //把活动Id和人员状态插入
        for (CreateUserByActivity userParam : userParams) {
            userParam.setActivityId(activityId);
            userParam.setStatus(ActivityUserStatusEnum.INIT.name());
        }
        //表批量存储
        activityUserMapper.batchInsert(userParams);


        // 整合完整的活动信息，存放 redis
        // activityId: ActivityDetailDTO:活动+奖品+人员
        // 先获取奖品基本属性列表
        // 获取需要查询的奖品id
        List<Long> prizeIds = request.getActivityPrizeList().stream()
                .map(CreatePrizeByActivity::getPrizeId)
                .distinct()
                .collect(Collectors.toList());

        List<PrizeInfo> prizeInfoList = prizeMapper.selectBatchIds(prizeIds);

        ActivityDetailInfo detailInfo = convertToActivityDetailInfo(activityInfo, userParams,
                prizeInfoList, prizeParams);

        cacheActivity(detailInfo);


        //6 构造返回
        return  CreateActivityResponse.builder()
                .activityId(activityInfo.getId())
                .build();

    }

    @Override
    public FindActivityListResponse findActivityList(int currentPage, int pageSize) {

        // 1. 创建分页对象：page(当前页, 每页条数)
        Page<ActivityInfo> page = new Page<>(currentPage, pageSize);
        // 2. 构造查询条件（按id倒序）
        LambdaQueryWrapper<ActivityInfo> wrapper = Wrappers.lambdaQuery();
        wrapper.orderByDesc(ActivityInfo::getId);
        // 3. 执行分页查询v
        IPage<ActivityInfo> iPage = activityMapper.selectPage(page, wrapper);
        // 4. 获取结果
        List<ActivityInfo> activityInfoList = iPage.getRecords();
        long total = iPage.getTotal();
        // 5 构造返回
        return FindActivityListResponse.builder()
                .total(total)
                .records(activityInfoList)
                .build();
    }

    @Override
    public ActivityDetailInfo getActivityDetail(Long activityId) {

        if (null == activityId) {
            log.warn("查询活动详细信息失败，activityId为空！");
            return null;
        }
        // 查询 redis
        ActivityDetailInfo detailDTO = getActivityFromCache(activityId);
        if (null != detailDTO) {
            log.info("查询活动详细信息成功！detailDTO={}",
                    JacksonUtil.writeValueAsString(detailDTO));
            return detailDTO;
        }
        //redis中不存在，根据数据库构建，存到内存中，并返回
        //活动表
        ActivityInfo activityInfo = activityMapper.selectById(activityId);

        //活动奖品表
        //构建条件查询
        LambdaQueryWrapper<CreatePrizeByActivity> pWrapper = Wrappers.lambdaQuery();
        pWrapper.eq(CreatePrizeByActivity::getActivityId,activityId);
        //执行查询
        List<CreatePrizeByActivity> activityPrizeList = activityPrizeMapper.selectList(pWrapper);

        //活动人员表
        //构建条件查询
        LambdaQueryWrapper<CreateUserByActivity> uWrapper = Wrappers.lambdaQuery();
        uWrapper.eq(CreateUserByActivity::getActivityId,activityId);
        //执行查询
        List<CreateUserByActivity> activityUserList = activityUserMapper.selectList(uWrapper);

        //奖品表
        List<Long> prizeIds = activityPrizeList.stream()
                         .map(CreatePrizeByActivity::getPrizeId)
                         .toList();
        List<PrizeInfo> prizeInfoList = prizeMapper.selectBatchIds(prizeIds);


        detailDTO = convertToActivityDetailInfo(activityInfo, activityUserList, prizeInfoList, activityPrizeList);
        cacheActivity(detailDTO);

        return detailDTO;
    }

    @Override
    public void cacheActivity(Long activityId) {

        //活动表
        ActivityInfo activityInfo = activityMapper.selectById(activityId);

        //活动奖品表
        //构建条件查询
        LambdaQueryWrapper<CreatePrizeByActivity> pWrapper = Wrappers.lambdaQuery();
        pWrapper.eq(CreatePrizeByActivity::getActivityId,activityId);
        //执行查询
        List<CreatePrizeByActivity> activityPrizeList = activityPrizeMapper.selectList(pWrapper);

        //活动人员表
        //构建条件查询
        LambdaQueryWrapper<CreateUserByActivity> uWrapper = Wrappers.lambdaQuery();
        uWrapper.eq(CreateUserByActivity::getActivityId,activityId);
        //执行查询
        List<CreateUserByActivity> activityUserList = activityUserMapper.selectList(uWrapper);

        //奖品表
        List<Long> prizeIds = activityPrizeList.stream()
                .map(CreatePrizeByActivity::getPrizeId)
                .toList();
        List<PrizeInfo> prizeInfoList = prizeMapper.selectBatchIds(prizeIds);

        ActivityDetailInfo detailDTO = convertToActivityDetailInfo(activityInfo, activityUserList, prizeInfoList, activityPrizeList);

        cacheActivity(detailDTO);
    }


    //把所有信息转换整合成ActivityDetailInfo
    private ActivityDetailInfo convertToActivityDetailInfo(ActivityInfo activityInfo,
                                                           List<CreateUserByActivity> userParams,
                                                           List<PrizeInfo> prizeInfoList,
                                                           List<CreatePrizeByActivity> prizeParams) {

        ActivityDetailInfo detailInfo = new ActivityDetailInfo();
        detailInfo.setActivityId(activityInfo.getId());
        detailInfo.setActivityName(activityInfo.getActivityName());
        detailInfo.setDesc(activityInfo.getDescription());
        detailInfo.setStatus(activityInfo.getStatus());

        List<ActivityDetailInfo.PrizeDTO> prizeDTOList = prizeParams.stream()
                .map(apDO -> {
                    ActivityDetailInfo.PrizeDTO prizeDTO = new ActivityDetailInfo.PrizeDTO();
                    prizeDTO.setPrizeId(apDO.getPrizeId());
                    Optional<PrizeInfo> optionalPrizeDO = prizeInfoList.stream()
                            .filter(prizeDO -> prizeDO.getId().equals(apDO.getPrizeId()))
                            .findFirst();
                    // 如果PrizeDO为空，不执行当前方法，不为空才执行
                    optionalPrizeDO.ifPresent(prizeDO -> {
                        prizeDTO.setName(prizeDO.getName());
                        prizeDTO.setImageUrl(prizeDO.getImageUrl());
                        prizeDTO.setPrice(prizeDO.getPrice());
                        prizeDTO.setDescription(prizeDO.getDescription());
                    });
                    prizeDTO.setTiers(apDO.getPrizeTiers());
                    prizeDTO.setPrizeAmount(apDO.getPrizeAmount());
                    prizeDTO.setStatus(apDO.getStatus());
                    return prizeDTO;
                }).collect(Collectors.toList());
        detailInfo.setPrizeDTOList(prizeDTOList);

        List<ActivityDetailInfo.UserDTO> userDTOList = userParams.stream()
                .map(auDO -> {
                    ActivityDetailInfo.UserDTO userDTO = new ActivityDetailInfo.UserDTO();
                    userDTO.setUserId(auDO.getUserId());
                    userDTO.setUserName(auDO.getUserName());
                    userDTO.setStatus(auDO.getStatus());
                    return userDTO;
                }).collect(Collectors.toList());
        detailInfo.setUserDTOList(userDTOList);

        return detailInfo;
    }



    //把ActivityDetailInfo存储到内存中
    private void cacheActivity(ActivityDetailInfo detailDTO) {
        // key: ACTIVITY_12
        // value: ActivityDetailDTO(json)
        if (null == detailDTO || null == detailDTO.getActivityId()) {
            log.warn("要缓存的活动信息不存在!");
            return;
        }
        try {
            redisUtil.set(ACTIVITY_PREFIX + detailDTO.getActivityId(),
                    JacksonUtil.writeValueAsString(detailDTO),
                    ACTIVITY_TIMEOUT);
        } catch (Exception e) {
            log.error("缓存活动异常，ActivityDetailDTO={}",
                    JacksonUtil.writeValueAsString(detailDTO),
                    e);
        }
    }


    /**
     * 根据活动id从缓存中获取活动详细信息
     *
     * @param activityId
     * @return
     */
    private ActivityDetailInfo getActivityFromCache(Long activityId) {
        if (null == activityId) {
            log.warn("获取缓存活动数据的activityId为空！");
            return null;
        }
        try {
            String str = redisUtil.get(ACTIVITY_PREFIX + activityId);
            if (!StringUtils.hasText(str)) {
                log.info("获取的缓存活动数据为空！key={}", ACTIVITY_PREFIX + activityId);
                return null;
            }
            return JacksonUtil.readValue(str, ActivityDetailInfo.class);
        } catch (Exception e) {
            log.error("从缓存中获取活动信息异常，key={}", ACTIVITY_PREFIX + activityId, e);
            return null;
        }
    }

    private void checkActivityInfo(CreateActivityRequest param) {
        if (null == param) {
            throw new ServiceException(500,"创建活动参数有误");
        }

        // 人员id在人员表中是否存在
        // 1 2 3  ->  1 2
        List<Long> userIds = param.getActivityUserList()
                .stream()
                .map(CreateUserByActivity::getUserId)
                .distinct()
                .collect(Collectors.toList());

        List<Long> existUserIds = userMapper.selectExistByIds(userIds);

        if (CollectionUtils.isEmpty(existUserIds)) {
            throw new ServiceException(500,"创建活动参数有误");
        }
        userIds.forEach(id -> {
            if (!existUserIds.contains(id)) {
                throw new ServiceException(500,"创建活动参数有误");
            }
        });

        // 奖品id在奖品表中是否存在
        List<Long> prizeIds = param.getActivityPrizeList()
                .stream()
                .map(CreatePrizeByActivity::getPrizeId)
                .distinct()
                .collect(Collectors.toList());

        List<Long> existPrizeIds = prizeMapper.selectExistByIds(prizeIds);

        if (CollectionUtils.isEmpty(existPrizeIds)) {
            throw new ServiceException(500,"创建活动参数有误");
        }
        prizeIds.forEach(id -> {
            if (!existPrizeIds.contains(id)) {
                throw new ServiceException(500,"创建活动参数有误");
            }
        });

        // 人员数量大于等于奖品数量
        // 2个奖品 2 1
        int userAmount = param.getActivityUserList().size();
        long prizeAmount = param.getActivityPrizeList()
                .stream()
                .mapToLong(CreatePrizeByActivity::getPrizeAmount) // 2 1
                .sum();
        if (userAmount < prizeAmount) {
            throw new ServiceException(500,"创建活动参数有误");
        }

        // 校验活动奖品等级有效性
        param.getActivityPrizeList().forEach(prize -> {
            if (null == ActivityPrizeLevelEnum.forName(prize.getPrizeTiers())) {
                throw new ServiceException(500,"创建活动参数有误");
            }
        });

    }

}
