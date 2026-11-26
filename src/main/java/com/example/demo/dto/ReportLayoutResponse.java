package com.example.demo.dto;

import java.math.BigDecimal;

import com.example.demo.entity.ReportLayout;

/**
 * 画面（JavaScript）に返すレイアウト1行分
 * record は Java 16 から使える書き方。
 * コンストラクタ、getter、equals、toString が自動で作られるので、
 * DTO のように値を運ぶだけのクラスに向いています。
 * getter は getX() ではなく x() という名前になります。
 */
public record ReportLayoutResponse(
		Integer lineNo,
		String itemType,
		String valueType,
		String outValue,
		BigDecimal x,
		BigDecimal x2,
		BigDecimal y,
		BigDecimal y2,
		BigDecimal justify,
		String fontName,
		BigDecimal fontSize,
		String format,
		BigDecimal linewidth,
		String margin,
		String repeatCount) {

	/** エンティティから変換する */
	public static ReportLayoutResponse from(ReportLayout e) {
		return new ReportLayoutResponse(
				e.getLineNo(), e.getItemType(), e.getValueType(), e.getOutValue(),
				e.getX(), e.getX2(), e.getY(), e.getY2(),
				e.getJustify(), e.getFontName(), e.getFontSize(), e.getFormat(),
				e.getLinewidth(), e.getMargin(), e.getRepeatCount());
	}
}