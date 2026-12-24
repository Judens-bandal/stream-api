package com.stream.stream.info.repository;

import com.stream.stream.info.entity.InfoEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Optional;

@Mapper
public interface InfoMyBatis {
    @Select("SELECT id, name FROM infos WHERE id = #{id}")
    Optional<InfoEntity> findById(@Param("id") Integer id);


    @Select("""
            SELECT
             id,
             name,
             department
             FROM infos
             ORDER BY id DESC
              LIMIT #{limit} OFFSET #{offset}
            """)
    List<InfoEntity> findPage(@Param("limit") int limit, @Param("offset") int offset);

    @Select("SELECT COUNT(*) FROM infos")
    long countInfos();

    @Select("SELECT * FROM infos WHERE name LIKE '%BOT%'")
    List<InfoEntity> findAllBot();


}
