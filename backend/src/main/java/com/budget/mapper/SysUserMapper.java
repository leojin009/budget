package com.budget.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.budget.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    List<String> selectRoleCodesByUserId(@Param("userId") Long userId);
}
