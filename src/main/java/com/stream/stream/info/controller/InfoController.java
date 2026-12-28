package com.stream.stream.info.controller;

import com.stream.stream.info.dto.InfoDto;
import com.stream.stream.info.dto.InfoRes;
import com.stream.stream.shared.response.MultiResponse;
import com.stream.stream.shared.response.SingleResponse;
import com.stream.stream.info.service.InfoService;
import com.stream.stream.shared.response.ApiResponse;
import com.stream.stream.error.exception.ExceptionCode;
import com.stream.stream.error.web.ValidationErrorCode;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.websocket.server.PathParam;
import lombok.AllArgsConstructor;
import lombok.Data;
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
    public ResponseEntity<ApiResponse<InfoRes.InfoMainRes>> createInfo(@Valid @RequestBody InfoDto.InfoReq infoReq) {
        ApiResponse<InfoRes.InfoMainRes> response = infoService.createInfo(infoReq);
        return ResponseEntity.ok(response);
    }

    @GetMapping()
    public ResponseEntity getInfos() {
        List<InfoRes.InfoMainRes> infos = infoService.getInfos();

        return new ResponseEntity<>(new MultiResponse<>(infos), HttpStatus.OK);
    }

    @PutMapping("/update{id}")
    public ResponseEntity updateInfo(@RequestParam("id") int id, @Valid @RequestBody InfoDto.InfoReq req ) {
        ApiResponse<InfoRes.InfoMainRes> response = infoService.updateInfo(req, id);
        return new ResponseEntity<>(new SingleResponse<>(response.getData()), HttpStatus.OK);
    }

    @GetMapping("/t{id}")
    public  ResponseEntity getInfo(@PathVariable("id") int id ) {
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
    public ApiResponse<List<InfoRes.InfoMainRes>> getBots( ) {
        return infoService.getAllBot();
    }
}
