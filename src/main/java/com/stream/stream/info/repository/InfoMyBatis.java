package com.stream.stream.info.repository;

import com.stream.stream.info.entity.InfoEntity;
import com.stream.stream.security.policy.SecOps;
import jakarta.validation.constraints.NotBlank;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Optional;

@Mapper
public interface InfoMyBatis {
    @Select("SELECT id, name FROM infos WHERE id = #{id}")
    Optional<InfoEntity> findById(@Param("id") Integer id);

//pagination
//    @Select("""
//            SELECT
//             id,
//             name,
//             department
//             FROM infos
//             ORDER BY id DESC
//              LIMIT #{limit} OFFSET #{offset}
//            """)
//    List<InfoEntity> findPage(@Param("limit") int limit, @Param("offset") int offset);

    @Select("SELECT COUNT(*) FROM infos")
    long countInfos();

    @Select("SELECT * FROM infos WHERE name LIKE '%BOT%'")
    List<InfoEntity> findAllBot();


    @SelectProvider(type = Info_DbSql.class, method = "getInfosByPage")
    List<InfoEntity> findInfosByPage(@Param("limit") int limit, @Param("offset") int offset);


    @SecOps(SecOps.Operation.WRITE)
    @InsertProvider(type = Info_DbSql.class, method = "insertInfo")
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    int insertInfo(InfoEntity info);

    class Info_DbSql{

        public String getInfosByPage(int limit, int offset) {
            return "SELECT \n " +
                    "id,\n" +
                    " name,\n" +
                    "department\n" +
                    "FROM \n" +
                    " infos \n" +
                    "ORDER BY\n" +
                    " id \n" +
                    " DESC LIMIT #{limit} \n"+
                    " OFFSET #{offset} \n";
        }

        public String insertInfo(InfoEntity info) {
            return "INSERT INTO infos(\n" +
                    " name,\n" +
                    "department\n" +
                    ") VALUES \n" +
                    "(#{name}, #{department})";
        }
    }

}
