package com.example.demo.entity;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter //getter作成
@Setter //setter作成
@NoArgsConstructor //引数無しのコンストラクタ
@AllArgsConstructor //全項目を受け取るコンストラクタ
@EqualsAndHashCode //equals() と hashCode() を作る

public class ReportLayoutId implements Serializable{
	private String reportId;
	private Integer lineNo;
}
