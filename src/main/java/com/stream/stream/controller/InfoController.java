package com.stream.stream.controller;

import com.stream.stream.dtos.InfoDto;
import com.stream.stream.dtos.InfoRes;
import com.stream.stream.service.InfoService;
import com.stream.stream.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Data;
import org.apache.ibatis.annotations.Param;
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
    public ResponseEntity<ApiResponse<InfoRes.InfoMainRes>> createInfo(@Valid @RequestBody InfoDto.InfoReq infoReq) {
        ApiResponse<InfoRes.InfoMainRes> response = infoService.createInfo(infoReq);
        return ResponseEntity.ok(response);
    }

    @GetMapping()
    public ApiResponse<List<InfoRes.InfoMainRes>> getInfos() {
        return infoService.getInfos();
    }

    @GetMapping("/t{id}")
    public ApiResponse<InfoRes.InfoName> getInfo(@Param("id") int id) {
        return infoService.getInfo(id);
    }

    @GetMapping("/paged")
    public InfoRes.PagedRes<InfoRes.InfoMainRes> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return infoService.getPageInfos(page, size);
    }

    @GetMapping("/bots")
    public ApiResponse<List<InfoRes.InfoMainRes>> getBots() {
        return infoService.getAllBot();
    }
}
