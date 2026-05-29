package com.example.lotterysystem.Service;


import com.example.lotterysystem.dto.request.LoginRequest;
import com.example.lotterysystem.dto.request.RegisterRequest;
import com.example.lotterysystem.dto.response.LoginResponse;
import com.example.lotterysystem.dto.response.RegisterResponse;
import com.example.lotterysystem.entity.UserInfo;

import java.util.List;

public interface UserService {

    RegisterResponse userRegister(RegisterRequest request);

    LoginResponse userLogin(LoginRequest request);

    List<UserInfo> findUserInfo(String identity);

}
