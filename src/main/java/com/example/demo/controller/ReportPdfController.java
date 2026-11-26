package com.example.demo.controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.example.demo.service.ReportLayoutService;
import com.example.demo.service.ReportPdfService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Controller
@RequiredArgsConstructor
@Slf4j
public class ReportPdfController {
	private final ReportPdfService reportPdfService;
	private final ReportLayoutService reportLayoutService;

	@GetMapping("/reports/{reportId}/pdf")
	public ResponseEntity<byte[]> toPdf(@PathVariable String reportId) throws IOException {

		if (reportLayoutService.getLayouts(reportId).isEmpty()) {
			return ResponseEntity.notFound().build();
		}
		byte[] pdf = reportPdfService.createPdf(reportId);
		return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename("report_" + reportId + ".pdf").build().toString()).body(pdf);

	}

	/**
	 * PDF を作れなかったとき（フォントファイルが見つからない など）
	 *  ・この Controller の中に書いた @ExceptionHandler は、この Controller の例外だけを受け取る
	 *  ・詳しい原因（スタックトレース）はログへ、利用者には分かりやすい文だけを返す
	 */
	@ExceptionHandler(IOException.class)
	public ResponseEntity<String> failedPdfCreate(IOException ex) {
		log.error("PDF の作成に失敗しました。", ex);
		// 500 で返す。子ウィンドウで文字化けしないように「text/plain; charset=UTF-8」にする
		return ResponseEntity.internalServerError()
				.contentType(new MediaType(
						MediaType.TEXT_PLAIN,
						StandardCharsets.UTF_8))
				.body("PDF を作成できませんでした。管理者に連絡してください。");

	}
}