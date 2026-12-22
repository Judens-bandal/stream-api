package com.stream.stream.repo;

import com.stream.stream.entity.InfoEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Optional;

@Mapper
public interface InfoMyBatis {
    @Select("SELECT id, name FROM infos WHERE id = #{id}")
    Optional<InfoEntity> findById(@Param("id") Integer id);
}
