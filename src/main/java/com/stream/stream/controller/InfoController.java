package com.stream.stream.controller;

import com.stream.stream.dtos.InfoDto;
import com.stream.stream.dtos.InfoRes;
import com.stream.stream.response.MultiResponse;
import com.stream.stream.response.SingleResponse;
import com.stream.stream.service.InfoService;
import com.stream.stream.response.ApiResponse;
import com.stream.stream.utils.ExceptionCode;
import com.stream.stream.utils.ValidationErrorCode;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Data;
import org.apache.ibatis.annotations.Param;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Data
@RestController
@AllArgsConstructor
@RequestMapping("/info")
public class InfoController {
    private final InfoService infoService;

    @PostMapping("/create")
    @ValidationErrorCode(ExceptionCode.CREATE_INFO_ERR)
    public ResponseEntity<ApiResponse<InfoRes.InfoMainRes>> createInfo(@Valid @RequestBody InfoDto.InfoReq infoReq) {
        ApiResponse<InfoRes.InfoMainRes> response = infoService.createInfo(infoReq);
        return ResponseEntity.ok(response);
    }

    @GetMapping()
    public ResponseEntity getInfos() {
        List<InfoRes.InfoMainRes> infos = infoService.getInfos();

        return new ResponseEntity<>(new MultiResponse<>(infos), HttpStatus.OK);
    }

    @GetMapping("/t{id}")
    public  ResponseEntity getInfo(@Param("id") int id) {
        InfoRes.InfoName info = infoService.getInfo(id);

        return new ResponseEntity<>(new SingleResponse<>(info), HttpStatus.OK);
    }

    @GetMapping("/paged")
    public ResponseEntity<InfoRes.PagedRes<InfoRes.InfoMainRes>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(infoService.getPageInfos(page, size));
    }

    @GetMapping("/bots")
    public ApiResponse<List<InfoRes.InfoMainRes>> getBots() {
        return infoService.getAllBot();
    }
}
