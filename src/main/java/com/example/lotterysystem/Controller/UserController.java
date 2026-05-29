package com.example.lotterysystem.Controller;


import com.example.lotterysystem.Common.Utils.Result;
import com.example.lotterysystem.Service.impl.MessageValCodeServiceImpl;
import com.example.lotterysystem.Service.impl.UserServiceImpl;
import com.example.lotterysystem.dto.request.LoginRequest;
import com.example.lotterysystem.dto.request.RegisterRequest;
import com.example.lotterysystem.dto.response.LoginResponse;
import com.example.lotterysystem.dto.response.RegisterResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/user")
public class UserController {
    @Autowired
    private UserServiceImpl userService;
    @Autowired
    private MessageValCodeServiceImpl messageValCodeService;

    @RequestMapping("/register")
    public Result<RegisterResponse> userRegister(@Validated @RequestBody RegisterRequest registerRequest){
        return Result.success("注册成功",userService.userRegister(registerRequest));
    }


    @RequestMapping("/sendSMSCode")
    public Result<String> getSMSCode(String phoneNumber){
        messageValCodeService.sendVerificationCode(phoneNumber);
        return Result.success("","验证码已经发送");
    }

    @RequestMapping("/login")
    public Result<LoginResponse> userLogin(@RequestBody LoginRequest loginRequest){
        return Result.success("登录成功",userService.userLogin(loginRequest));
    }

}
