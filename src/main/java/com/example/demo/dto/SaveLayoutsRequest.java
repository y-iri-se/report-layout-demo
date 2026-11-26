package com.example.demo.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;


/**
 * 登録時に送られる JSON 全体   { "layouts": [ ... ] }
 */
public record SaveLayoutsRequest(

		@NotEmpty(message ="登録する内容がありません。")
		// 行数の上限（誰でも触れる公開デモで、大量のデータを送られないように）
		//   画面（report.js の MAX_ROWS）でも止めているが、API を直接呼ばれることもあるのでサーバーでも必ずチェックする
		// リストの「中身」もチェックさせるため、型引数の中に @Valid を書く
		@Size(max = 100, message = "サンプルで1つの帳票に登録できるのは 100 行までです。")
		List<@Valid ReportLayoutRequest> layouts) {
	
}