package com.example.demo.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** 画面を返す Controller（Thymeleaf のテンプレート名を返す） */
@Controller
public class ReportPageController {

	/** トップ（/）を開いたときは、帳票の画面へ移動させる（公開 URL をそのまま開いてもエラーにならないように） */
	@GetMapping("/")
	public String toTop() {
		return "redirect:/reports";
	}

	/** 帳票出力業務の画面（templates/report.html） */
	@GetMapping("/reports")
	public String toReportDisp() {
		return "report";
	}
}
