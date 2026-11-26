package com.example.demo.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.dto.CodeMatrixResponse;
import com.example.demo.service.CodeMatrixService;
import com.google.zxing.common.BitMatrix;

import lombok.RequiredArgsConstructor;

/**
 * QR・バーコードのマス目を返す API（画面のキャンバス表示用）
 *   GET /api/codes/matrix?itemType=QR&format=&value=https://example.com
 *   → 200 { "width": 21, "height": 21, "rows": ["1011…", …] }
 *   → 400 { "errors": ["JAN は数字 12～13 桁で入力してください。"] }（変換できないとき）
 *  ・変換できないときの IllegalArgumentException は ApiExceptionHandler が 400 にする
 *    （ここで try-catch して投げ直す必要はない）
 */
@RestController
@RequestMapping("/api/codes")
@RequiredArgsConstructor
public class CodeApiController {
	private final CodeMatrixService codeMatrixService;

	@GetMapping("/matrix")
	public CodeMatrixResponse matrix(@RequestParam String itemType,
			@RequestParam(required = false) String format, // QR のときは空
			@RequestParam String value) {
		BitMatrix cells = codeMatrixService.encode(itemType, format, value);
		return CodeMatrixResponse.from(cells);
	}
}
