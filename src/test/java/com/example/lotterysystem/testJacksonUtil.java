package com.example.lotterysystem;

import com.example.lotterysystem.Common.Utils.JacksonUtil;
import com.example.lotterysystem.Common.Utils.Result;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class testJacksonUtil {

    @Test
    void JUTest(){
        Result<Object> result = Result.success("cg",null);
        String s = JacksonUtil.writeValueAsString(result);
        System.out.println(s);
    }

}
