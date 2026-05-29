package com.example.lotterysystem.Service.impl;

import com.example.lotterysystem.Common.Exception.ServiceException;
import com.example.lotterysystem.Common.Utils.EncryptUtil;
import com.example.lotterysystem.Common.Utils.Identity;
import com.example.lotterysystem.Common.Utils.JwtUtil_WithoutRedis;
import com.example.lotterysystem.Common.Utils.RegexUtil;
import com.example.lotterysystem.Mapper.UserMapper;
import com.example.lotterysystem.Service.UserService;
import com.example.lotterysystem.dto.request.LoginRequest;
import com.example.lotterysystem.dto.request.RegisterRequest;
import com.example.lotterysystem.dto.response.LoginResponse;
import com.example.lotterysystem.dto.response.RegisterResponse;
import com.example.lotterysystem.entity.UserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;


@Service
@Slf4j
public class UserServiceImpl implements UserService {

    @Autowired
    private UserMapper userMapper;
    @Autowired
    private MessageValCodeServiceImpl messageValCodeService;

    @Override
    public RegisterResponse userRegister(RegisterRequest request) {
        //1 参数校验，不通过直接抛出异常
        valArgs(request);
        //2 注册,插入数据
        UserInfo userInfo = new UserInfo();
        userInfo.setUserName(request.getName());
        userInfo.setEmail(EncryptUtil.encoderPhoneNumberOrEmail(request.getEmail()));
        userInfo.setPhoneNumber(EncryptUtil.encoderPhoneNumberOrEmail(request.getPhoneNumber()));
        userInfo.setPassword(EncryptUtil.encoderPassword(request.getPassword()));
        userInfo.setIdentity(request.getIdentity());
        int insert = userMapper.insert(userInfo);

        return RegisterResponse.builder()
                .userId(userInfo.getId())
                .build();
    }

    @Override
    public LoginResponse userLogin(LoginRequest request) {
        // 1 先进行参数校验
        if (request.getLoginPassword().isEmpty()&&request.getLoginValCode().isEmpty()){
            throw new ServiceException(500,"传参错误，密码和验证码都是空");
        }
        //2 检查数据库是否有这个用户
        String loginName = request.getLoginName();
        UserInfo userInfo = userMapper.selectByloginName(loginName);
        if (userInfo ==null){
            throw new ServiceException(500,"请先注册");
        }

        //3 判断是那种登录方式
        //验证码不为空，默认为验证码登录
        if (!request.getLoginValCode().isEmpty()){
            // 校验手机号
            if (!RegexUtil.checkMobile(loginName)) {
                throw new ServiceException(500,"手机号格式错误");
            }
            //尝试从内存中获取验证码
            String verificationCode = messageValCodeService.getVerificationCode(loginName);
            if (!request.getLoginValCode().equals(verificationCode)){
                throw new ServiceException(500,"验证码错误，请重新获取验证码");
            }
        }
        //密码登录
        String password = EncryptUtil.encoderPassword(request.getLoginPassword());
        if (!password.equals(userInfo.getPassword())){
            throw new ServiceException(500,"密码错误");
        }
        //3 登录操作
        //生成令牌
        Map<String, Object> claim = new HashMap<>();
        claim.put("id",userInfo.getId());
        claim.put("name",userInfo.getUserName());
        String jwt = JwtUtil_WithoutRedis.genJwt(claim);

        return LoginResponse.builder()
                .identity(request.getIdentity())
                .token(jwt)
                .build();
    }

    @Override
    public List<UserInfo> findUserInfo(String identity) {

        List<UserInfo> userInfoList = userMapper.selectUserListByIdentity(identity);

        return userInfoList;
    }


    //参数校验，不通过直接抛出异常
    private void valArgs(RegisterRequest request) {
        //校验request不为空
        if (request==null){
            throw new ServiceException(500,"注册请求参数为空");
        }
        //校验手机号格式和邮箱格式
        if (!RegexUtil.checkMail(request.getEmail())){
            throw new ServiceException(500,"邮箱格式错误");
        }
        if (!RegexUtil.checkMobile(request.getPhoneNumber())){
            throw new ServiceException(500,"手机号格式错误");
        }
        //校验身份
        if (request.getIdentity().equals(Identity.ADMIN.getIdentity()) && request.getPassword().isEmpty()){
            throw new ServiceException(500,"管理员注册请输入密码");
        } else if (!request.getIdentity().equals(Identity.NORMAL.getIdentity())
                && !request.getIdentity().equals(Identity.ADMIN.getIdentity())) {
            throw new ServiceException(500,"用户身份不合法");
        }

        //校验手机号和邮箱是否被使用过
        String maskedEmail = EncryptUtil.encoderPhoneNumberOrEmail(request.getEmail());
        if (userMapper.selectByEmail(maskedEmail)>0){
            throw new ServiceException(500,"邮箱已经被使用或已经注册，初始密码:123456");
        }
        String maskedPhoneNumber = EncryptUtil.encoderPhoneNumberOrEmail(request.getPhoneNumber());
        if (userMapper.selectByPhoneNumber(maskedPhoneNumber)>0){
            throw new ServiceException(500,"手机号已经被使用或已经注册，初始密码:123456");
        }
    }

}
