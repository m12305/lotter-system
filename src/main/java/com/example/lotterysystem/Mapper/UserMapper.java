package com.example.lotterysystem.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.lotterysystem.entity.UserInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserMapper extends BaseMapper<UserInfo> {

    @Select("select count(*) from `user` where email = #{email}")
    int selectByEmail(String email);

    @Select("select count(*) from `user` where phone_number = #{phoneNumber}")
    int selectByPhoneNumber(String phoneNumber);

    @Select("select count * from `user` " +
            "where (phone_number = #{loginName} or email = #{loginName})")
    UserInfo selectByloginName(@Param("loginName") String loginName);


    @Select("<script>" +
            " select id from user" +
            " where id in" +
            " <foreach item='item' collection='items' open='(' separator=',' close=')'>" +
            " #{item}" +
            " </foreach>" +
            " </script>")
    List<Long> selectExistByIds(@Param("items") List<Long> ids);

    @Select("<script>" +
            " select * from user" +
            " <if test=\"identity!=null\">" +
            "    where identity = #{identity}" +
            " </if>" +
            " order by id desc" +
            " </script>")
    List<UserInfo> selectUserListByIdentity(@Param("identity")String identity);
}
