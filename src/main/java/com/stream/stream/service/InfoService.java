package com.stream.stream.service;

import com.stream.stream.common.config.SecOps;
import com.stream.stream.dtos.InfoRes;
import com.stream.stream.dtos.InfoDto;
import com.stream.stream.entity.InfoEntity;
import com.stream.stream.repo.InfoMyBatis;
import com.stream.stream.repo.InfoRepository;
import com.stream.stream.response.ApiResponse;
import com.stream.stream.utils.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@SecOps(SecOps.Operation.READ)
public class InfoService {

    private final InfoRepository infoRepository;
    private final InfoMyBatis infoMyBatis;

    @SecOps(SecOps.Operation.WRITE)
    public ApiResponse<InfoRes.InfoMainRes>createInfo(InfoDto.InfoReq infoReq) {
        try {
            InfoEntity create = InfoEntity.builder()
                    .name(infoReq.getName()  + ".BOT")
                    .department(infoReq.getDepartment())
                    .build();

            InfoEntity save = infoRepository.save(create);
            InfoRes.InfoMainRes data = new InfoRes.InfoMainRes();
            data.setId(save.getId());
            data.setName(save.getName());
            data.setDepartment(save.getDepartment());

            return ApiResponse.<InfoRes.InfoMainRes>builder()
                    .code(0)
                    .data(data)
                    .build();

        } catch (RuntimeException e) {
            throw new RuntimeException("Failed to create info: " + e.getMessage(), e);
        }

    }

    @SecOps(SecOps.Operation.READ)
    public ApiResponse<InfoRes.InfoName> getInfo(int id) {
       try {
           InfoEntity infoEntity = infoMyBatis.findById(id)
                   .orElseThrow(() -> new ResourceNotFoundException(
                           "Info not found with id: " + id));

           InfoRes.InfoName infoName = new InfoRes.InfoName();
           infoName.setId(infoEntity.getId());
           infoName.setName(infoEntity.getName());


           return ApiResponse.<InfoRes.InfoName>builder()
                   .code(0)
                   .data(infoName)
                   .build();
       } catch (ResourceNotFoundException e) {
           throw e;
       } catch (Exception e) {
           throw new RuntimeException("Failed to fetch info for id: " + id, e);
       }
    }

    @SecOps(SecOps.Operation.READ)
    public ApiResponse<List<InfoRes.InfoMainRes>> getInfos() {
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

            return ApiResponse.<List<InfoRes.InfoMainRes>>builder()
                    .code(0)
                    .data(infoResList)
                    .build();
        } catch (Exception e) {
            throw new RuntimeException("Failed to fetch infos", e);
        }
    }


    @SecOps(SecOps.Operation.READ)
    public InfoRes.PagedRes<InfoRes.InfoMainRes> getPageInfos(int page, int size){
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = (safePage - 1) * safeSize;

        try {
            long total = infoMyBatis.countInfos();
            List<InfoEntity> infoEntities = infoMyBatis.findPage(safeSize,offset);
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
            throw new RuntimeException("Failed to fetch paged infos", e);
        }
    }

    @SecOps(SecOps.Operation.READ)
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
            throw new RuntimeException("Failed to fetch all bots", e);
        }
    }
}
