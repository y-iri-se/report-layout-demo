package com.example.demo.exception;

import java.util.List;

import lombok.Getter;


/**
 * レイアウトの並び順などのチェックで見つかったエラーを運ぶ例外
 *  ・RuntimeException にする理由
 *      ① throws を書かなくても投げられる
 *      ② @Transactional の中で投げると、自動でロールバックされる
 */
@Getter
public class LayoutValidationException extends RuntimeException {

	private final List<String> errorList;

	public LayoutValidationException(List<String> errorList) {
		super("レイアウトに誤りがあります");
		this.errorList = errorList;
	}

}