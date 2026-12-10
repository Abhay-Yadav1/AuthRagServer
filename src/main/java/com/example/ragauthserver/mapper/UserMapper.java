package com.example.ragauthserver.mapper;



import com.example.ragauthserver.model.UserAccount;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserMapper {
    UserAccount findByEmail(@Param("email") String email);
    List<String> findRolesByUserId(@Param("userId") Long userId);
    void insertUser(UserAccount user);
    void insertUserRole(@Param("userId") Long userId, @Param("roleName") String roleName);
}
