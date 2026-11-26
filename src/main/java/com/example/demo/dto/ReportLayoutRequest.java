package com.example.demo.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import com.example.demo.entity.ReportLayout;



/**
 * 画面から送られるレイアウト 1行分
 * （ReportLayoutResponse から lineNo を除いた項目。行番号はサーバーで振り直す）
 */
public record ReportLayoutRequest(

		// 種別の一覧は DB の CHECK 制約（V2 で QR・BC を追加）と合わせる
		@NotBlank(message = "種別は必須です")
		@Pattern(regexp = "^(F|H1|H2|H3|B1|B2|B3|L|CS|CE|QR|BC)$", message = "F / H1〜H3 / B1〜B3 / L / CS / CE / QR / BC のいずれかを選択してください。") 
		String itemType,

		@Pattern(regexp = "^(v|f)$", message = "文字を挿入する場合は、固定値か変数を選択してください。")
		String valueType,

		@Size(max = 50) 
		String outValue,

		// 座標の上限は A4 の長い辺（297mm）。A4 横では x が 297 まで使えるため、x・y とも 297 にしている
		//   （「どちらの向きでもありえない値」をはじくだけ。用紙からのはみ出しは画面で警告する）
		@DecimalMin("0") @DecimalMax("297")
		BigDecimal x,

		@DecimalMin("0") @DecimalMax("297")
		BigDecimal x2,
		
		@DecimalMin("0") @DecimalMax("297")
		BigDecimal y,
		
		@DecimalMin("0") @DecimalMax("297")
		BigDecimal y2,

		// 均等割り：0 以上（0 や未入力は「均等割りなし」）。文字数の目安なので 100 文字分までにしておく
		@DecimalMin(value = "0", message = "均等割りは 0 以上で入力してください。")
		@DecimalMax(value = "100", message = "均等割りは 100 以下で入力してください。")
		BigDecimal justify,

		@Size(max = 50)
		String fontName,

		// フォントサイズ：PDF に描けるように 1pt 以上
		@DecimalMin(value = "1", message = "フォントサイズは 1 以上で入力してください。")
		@Digits(integer = 3, fraction = 1,message = "整数3桁、小数1桁以内で入力してください。")
		BigDecimal fontSize,

		@Size(max = 30)
		String format,

		// ライン幅（mm）：0 以上 10 以下
		@DecimalMin(value = "0", message = "ライン幅は 0 以上で入力してください。")
		@DecimalMax(value = "10", message = "ライン幅は 10 以下で入力してください。")
		BigDecimal linewidth,

		@Pattern(
			    regexp = "^[0-9]+(\\.[0-9]+)?(,[0-9]+(\\.[0-9]+)?){3}$",
			    message = "余白は「上,下,左,右」の形式で入力してください。"
			)
		String margin,

		@Pattern(
			    regexp = "^[0-9]+(,[0-9]+){3}$",
			    message = "繰り返し回数は「上,下,左,右」の形式で入力してください。"
			)
		String repeatCount) {

	public ReportLayout toEntity(String reportId, int lineNo) {
		ReportLayout reportLayout = new ReportLayout();
		reportLayout.setReportId(reportId);
		reportLayout.setLineNo(lineNo);
		reportLayout.setItemType(itemType());
		reportLayout.setValueType(valueType());
		reportLayout.setOutValue(outValue());
		reportLayout.setX(x());
		reportLayout.setX2(x2());
		reportLayout.setY(y());
		reportLayout.setY2(y2());
		reportLayout.setJustify(justify());
		reportLayout.setFontName(fontName());
		reportLayout.setFontSize(fontSize());
		reportLayout.setFormat(format());
		reportLayout.setLinewidth(linewidth());
		reportLayout.setMargin(margin());
		reportLayout.setRepeatCount(repeatCount());
		return reportLayout;

	}
}