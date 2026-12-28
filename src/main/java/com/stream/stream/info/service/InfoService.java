package com.stream.stream.info.service;

import com.stream.stream.security.policy.SecOps;
import com.stream.stream.common.control.Permission;
import com.stream.stream.common.control.ServicePermissions;
import com.stream.stream.common.control.RequirePermission;
import com.stream.stream.common.control.ServicePermissionWRDU;
import com.stream.stream.info.dto.InfoRes;
import com.stream.stream.info.dto.InfoDto;
import com.stream.stream.info.entity.InfoEntity;
import com.stream.stream.info.repository.InfoMyBatis;
import com.stream.stream.info.repository.InfoRepository;
import com.stream.stream.shared.response.ApiResponse;
import com.stream.stream.error.exception.ExceptionCode;
import com.stream.stream.error.exception.Excep;
import com.stream.stream.error.exception.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
//@SecOps(SecOps.Operation.READ)
//@CacheConfig(cacheNames = "infoCache")
@ServicePermissions(ServicePermissionWRDU.InfoService)
public class InfoService {

    private final InfoRepository infoRepository;
    private final InfoMyBatis infoMyBatis;

    @SecOps(SecOps.Operation.WRITE)
    @RequirePermission(Permission.W)
//    @CacheEvict(key = "'getInfos'")
    public ApiResponse<InfoRes.InfoMainRes> createInfo(InfoDto.InfoReq infoReq) {
        try {
            InfoEntity save = InfoEntity.builder()
                    .name(infoReq.getName())
                    .department(infoReq.getDepartment())
                    .build();
            infoMyBatis.insertInfo(save); // id filled by useGeneratedKeys

            InfoRes.InfoMainRes data = new InfoRes.InfoMainRes();
            data.setId(save.getId());
            data.setName(save.getName());
            data.setDepartment(save.getDepartment());

            return ApiResponse.<InfoRes.InfoMainRes>builder()
                    .code(0)
                    .data(data)
                    .build();

        } catch (Exception e) {
            throw new Excep(ExceptionCode.CREATE_INFO_ERR, e);
        }

    }

    @RequirePermission(Permission.U)
    public ApiResponse<InfoRes.InfoMainRes> updateInfo(InfoDto.InfoReq req , int id){

        try {
            InfoEntity infoEntity = infoRepository.findById(id)
                    .orElseThrow(() -> new Excep(ExceptionCode.INFO_NOT_FOUND));

            infoEntity.setName(req.getName());
            infoEntity.setDepartment(req.getDepartment());

            infoRepository.save(infoEntity);

            InfoRes.InfoMainRes data = new InfoRes.InfoMainRes();
            data.setId(infoEntity.getId());
            data.setName(infoEntity.getName());
            data.setDepartment(infoEntity.getDepartment());

            return ApiResponse.<InfoRes.InfoMainRes>builder()
                    .code(0)
                    .data(data)
                    .build();
        } catch (Excep ex) {
            throw ex;
        } catch (Exception e) {
            throw new Excep(ExceptionCode.UPDATE_INFO_ERR, e);
        }
    }

    @SecOps(SecOps.Operation.READ)
    @RequirePermission(Permission.R)
    public InfoRes.InfoName getInfo(int id) {
       try {
           InfoEntity infoEntity = infoMyBatis.findById(id)
                   .orElseThrow(() -> new Excep(ExceptionCode.INFO_NOT_FOUND));

           InfoRes.InfoName infoName = new InfoRes.InfoName();
           infoName.setId(infoEntity.getId());
           infoName.setName(infoEntity.getName());


           return infoName;

       } catch (Excep excep){
              throw excep;
       } catch (Exception e) {
           throw new Excep(ExceptionCode.INFO_FETCH_ERR, e);
       }
    }

    @SecOps(SecOps.Operation.READ)
    @RequirePermission(Permission.R)
//    @Cacheable(key = "'getInfos'", unless = "#result == null || #result.isEmpty()")
    public List<InfoRes.InfoMainRes> getInfos() {
        try {
            List<InfoEntity> infoEntities = infoRepository.findAll();
            List<InfoRes.InfoMainRes> infoResList = infoEntities.stream()
                    .map(infoEntity -> {
                        InfoRes.InfoMainRes infoRes = new InfoRes.InfoMainRes();
                        infoRes.setId(infoEntity.getId());
                        infoRes.setName(infoEntity.getName());
                        infoRes.setDepartment(infoEntity.getDepartment());
                        return infoRes;

                    })
                    .toList();

            System.out.println("Fetched infos: " + infoResList); // Debugging log

            return  infoResList;
        } catch (Exception e) {
            throw new Excep(ExceptionCode.INFO_FETCH_ERR, e);
        }
    }


    @SecOps(SecOps.Operation.READ)
    @RequirePermission(Permission.R)
    public InfoRes.PagedRes<InfoRes.InfoMainRes> getPageInfos(int page, int size){
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = (safePage - 1) * safeSize;

        try {
            long total = infoMyBatis.countInfos();
            List<InfoEntity> infoEntities = infoMyBatis.findInfosByPage(safeSize,offset);
            List<InfoRes.InfoMainRes> infoResList = infoEntities.stream()
                    .map(infoEntity -> {
                        InfoRes.InfoMainRes infoRes = new InfoRes.InfoMainRes();
                        infoRes.setId(infoEntity.getId());
                        infoRes.setName(infoEntity.getName());
                        infoRes.setDepartment(infoEntity.getDepartment());
                        return infoRes;
                    })
                    .toList();
            return InfoRes.PagedRes.of(infoResList, safePage, safeSize, total);
        } catch (Exception e) {
            throw new Excep(ExceptionCode.INFO_FETCH_ERR, e);
        }
    }

    @SecOps(SecOps.Operation.READ)
    @RequirePermission(Permission.R)
    public ApiResponse<List<InfoRes.InfoMainRes>> getAllBot(){
        try {
            List<InfoEntity> bots = infoMyBatis.findAllBot();
            List<InfoRes.InfoMainRes> botResList = bots.stream()
                    .map(bot -> {
                        InfoRes.InfoMainRes botRes = new InfoRes.InfoMainRes();
                        botRes.setId(bot.getId());
                        botRes.setName(bot.getName());
                        botRes.setDepartment(bot.getDepartment());
                        return botRes;
                    })
                    .toList();
            return ApiResponse.<List<InfoRes.InfoMainRes>>builder()
                    .code(0)
                    .data(botResList)
                    .build();

        } catch (Exception e) {
            throw new Excep(ExceptionCode.INFO_FETCH_ERR, e);
        }
    }
}
