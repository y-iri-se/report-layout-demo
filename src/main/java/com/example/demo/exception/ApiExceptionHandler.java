package com.example.demo.exception;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.example.demo.controller.CodeApiController;
import com.example.demo.controller.ReportLayoutApiController;

/**
 * API で起きた例外を、画面が読める JSON（{ "errors": [...] }）にして返す
 *  ・@RestControllerAdvice は、何も指定しないと全ての Controller の例外を受け取る
 *  ・assignableTypes で API の Controller だけに絞っている
 *    （PDF の Controller の例外まで JSON にしないため。PDF 側は ReportPdfController の中で受け取る）
 */
@RestControllerAdvice(assignableTypes = { ReportLayoutApiController.class, CodeApiController.class })
public class ApiExceptionHandler {
	//メッセージ用対応表
	private static final Map<String, String> FIELD_LABELS = Map.ofEntries(Map.entry("reportId", "帳票ID"),
			Map.entry("lineNo", "行番号"),
			Map.entry("itemType", "種別"),
			Map.entry("valueType", "値の種類"),
			Map.entry("outValue", "出力値"),
			Map.entry("x", "座標 x"),
			Map.entry("x2", "終点 x2"),
			Map.entry("y", "座標 y"),
			Map.entry("y2", "終点 y2"),
			Map.entry("justify", "均等割り"),
			Map.entry("fontName", "フォント種類"),
			Map.entry("fontSize", "フォントサイズ"),
			Map.entry("format", "特殊フォーマット"),
			Map.entry("linewidth", "ライン幅"),
			Map.entry("margin", "余白"),
			Map.entry("repeatCount", "繰り返し回数"));
	// getField() の「layouts[番号].項目名」を、番号（1番目）と項目名（2番目）に分けるパターン
	// 定数名は慣習どおり大文字＋アンダースコア
	private static final Pattern FIELD_PATTERN = Pattern.compile("layouts\\[(\\d+)\\]\\.(\\w+)");

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<Map<String, List<String>>> handleValidation(MethodArgumentNotValidException ex) {
		List<String> errorsList = new ArrayList<>();
		for (FieldError error : ex.getBindingResult().getFieldErrors()) {
			//getFieldErrors()：エラーになった全件
			//getField()：その1件の項目名（例：layouts[2].x）
			errorsList.add(toMessage(error));
		}
		return ResponseEntity.badRequest().body(Map.of("errors", errorsList));
	}

	/**
	 * 項目名を、画面の利用者に分かる形にする
	 *   例："layouts[1].fontSize" と "整数3桁…" → "2行目：フォントサイズ：整数3桁…"
	 *  ・一致しないとき（"layouts" そのもののエラーなど）は、メッセージだけ返す
	 */
	private String toMessage(FieldError error) {
		Matcher result = FIELD_PATTERN.matcher(error.getField());
		if (result.matches()) {
			// 番号は 0 始まりなので +1 して「〇行目：」にする
			String num = (Integer.parseInt(result.group(1)) + 1) + "行目：";
			// 項目名を日本語に（表にない項目は英語のまま）
			String item = FIELD_LABELS.getOrDefault(result.group(2), result.group(2));
			return num + item + "：" + error.getDefaultMessage();
		}
		return error.getDefaultMessage();
	}

	/**
	 * 採番の上限エラー（Service の getNextReportId が投げる IllegalStateException）
	 *  ・ステータスは 409（CONFLICT ＝「今のデータの状態ではできない」）
	 *  ・画面は { "errors": [...] } の errors の中を読むので、ほかのハンドラーと同じ形で返す
	 */
	@ExceptionHandler(IllegalStateException.class)
	public ResponseEntity<Map<String, List<String>>> numberingValidation(IllegalStateException ex) {
		// 例外のメッセージを 1件だけのエラー一覧にして返す（List.of は 1件だけのリストを作る）
		return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("errors", List.of(ex.getMessage())));
	}

	/**
	 * QR・バーコードに変換できない（CodeMatrixService が投げる IllegalArgumentException）
	 *  ・入力の誤りなので 400
	 *  ・同じ例外クラスの @ExceptionHandler が 2つあると、Spring がどちらを使うか決められず起動に失敗する
	 */
	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<Map<String, List<String>>> changeValidation(IllegalArgumentException ex) {
		// 例外のメッセージを 1件だけのエラー一覧にして返す（List.of は 1件だけのリストを作る）
		return ResponseEntity.badRequest().body(Map.of("errors", List.of(ex.getMessage())));
	}

	@ExceptionHandler(LayoutValidationException.class)
	public ResponseEntity<Map<String, List<String>>> handleLayoutValidation(LayoutValidationException ex) {
		// 例外が持っているエラー一覧を、そのまま { "errors": [...] } にして返す
		return ResponseEntity.badRequest().body(Map.of("errors", ex.getErrorList()));
	}
}