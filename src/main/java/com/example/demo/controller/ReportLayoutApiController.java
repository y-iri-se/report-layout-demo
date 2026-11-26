package com.example.demo.controller;

import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.dto.ReportLayoutResponse;
import com.example.demo.dto.SaveLayoutsRequest;
import com.example.demo.service.ReportLayoutService;

import lombok.RequiredArgsConstructor;

@RestController // 戻り値の Java オブジェクトが自動でJSON にして返す
@RequestMapping("/api/reports") // このクラスの URL の先頭部分
@RequiredArgsConstructor
public class ReportLayoutApiController {

	private final ReportLayoutService reportLayoutService;

	/** プルダウン用：帳票ID一覧   GET /api/reports */
	@GetMapping
	public List<String> reportIds() {
		return reportLayoutService.getReportIds();
	}

	/** 検索：レイアウト取得   GET /api/reports/001/layouts */
	@GetMapping("/{reportId}/layouts")
	public List<ReportLayoutResponse> layouts(@PathVariable String reportId) {
		return reportLayoutService.getLayouts(reportId).stream()
				.map(ReportLayoutResponse::from)
				.toList();
	}

	/**
	 * 登録   PUT /api/reports/{reportId}/layouts
	 *  ・アノテーション：@PutMapping("/{reportId}/layouts")
	 *  ・引数
	 *      ① @PathVariable String reportId
	 *      ② @RequestBody @Valid SaveLayoutsRequest request
	 *         （@RequestBody = JSON を受け取る / @Valid = 1. 2. の入力チェックを実行する）
	 *  ・処理：Service の save(reportId, request.layouts()) を呼ぶ
	 *  ・戻り値：ResponseEntity<Void> で、成功なら ResponseEntity.ok().build()
	 *  ※ @Valid のチェックでエラーがあると、メソッドに入る前に
	 *     MethodArgumentNotValidException が投げられる（7. で受け取る）
	 */
	@PutMapping("/{reportId}/layouts")
	public ResponseEntity<Void> save(@PathVariable String reportId, @RequestBody @Valid SaveLayoutsRequest request) {
		reportLayoutService.save(reportId, request.layouts());
		ResponseEntity<Void> build  = ResponseEntity.ok().build();
		return build;

	}

	/**
	 * 採番   GET /api/reports/next-id
	 *  ・アノテーション：@GetMapping("/next-id")
	 *  ・処理：Service の getNextReportId() を呼ぶ
	 *  ・戻り値：Map<String, String>。Map.of("reportId", 採番結果) を返す
	 *      → JSON では { "reportId": "003" } になる
	 */
	@GetMapping("/next-id")
	public Map<String, String> nextReportId() {
		String resultNo = reportLayoutService.getNextReportId();
		return Map.of("reportId", resultNo);
	}
}