package com.stream.stream.service;

import com.stream.stream.dtos.InfoRes;
import com.stream.stream.dtos.InfoDto;
import com.stream.stream.entity.InfoEntity;
import com.stream.stream.repo.InfoMyBatis;
import com.stream.stream.repo.InfoRepository;
import com.stream.stream.response.ApiResponse;
import com.stream.stream.utils.exception.BadRequestException;
import com.stream.stream.utils.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class InfoService {

    private final InfoRepository infoRepository;
    private final InfoMyBatis infoMyBatis;

    public ApiResponse<InfoRes.InfoMainRes>createInfo(InfoDto.InfoReq infoReq) {
        try {
            InfoEntity create = InfoEntity.builder()
                    .name(infoReq.getName())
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
}
