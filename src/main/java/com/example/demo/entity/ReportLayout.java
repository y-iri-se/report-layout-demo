package com.example.demo.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity //このクラスが DBテーブルと対応するEntityクラス であることを示す
@Table(name = "report_layouts") //対応するテーブル名
@IdClass(ReportLayoutId.class) //複合主キー を使うことを表す
@Getter
@Setter
@NoArgsConstructor

public class ReportLayout {

	//主キー（2列とも @Id）
	//帳票ID：フィールドに合わせる
	@Id
	@Column(name = "report_id", length = 3)
	private String reportId;

	//振り番：フィールドに合わせる
	@Id
	@Column(name = "line_no")
	private Integer lineNo;

	//種別
	// ── 文字列（VARCHAR → String）
	@Column(name = "item_type", length = 5, nullable = false)
	private String itemType;

	//値種別
	// ── CHAR(1) は型を明示しないと validate でエラーになる
	@Column(name = "value_type", length = 1)
	@JdbcTypeCode(SqlTypes.CHAR)
	private String valueType;

	//出力値
	@Column(name = "outvalue", length = 50)
	private String outValue;

	//x軸
	// ── 数値（NUMERIC → BigDecimal）
	@Column(name = "x", precision = 10, scale = 4)
	private BigDecimal x;

	//x軸終点
	// ── 数値（NUMERIC → BigDecimal）
	@Column(name = "x2", precision = 10, scale = 4)
	private BigDecimal x2;

	//y軸
	// ── 数値（NUMERIC → BigDecimal）
	@Column(name = "y", precision = 10, scale = 4)
	private BigDecimal y;

	//y軸終点
	// ── 数値（NUMERIC → BigDecimal）
	@Column(name = "y2", precision = 10, scale = 4)
	private BigDecimal y2;

	//均等割り
	// ── 数値（NUMERIC → BigDecimal）
	@Column(name = "justify", precision = 10, scale = 4)
	private BigDecimal justify;

	//フォント
	@Column(name = "font_name", length = 50)
	private String fontName;

	//フォントサイズ
	// ── 数値（NUMERIC → BigDecimal）
	@Column(name = "font_size", precision = 4, scale = 1)
	private BigDecimal fontSize;

	//特殊フォーマット
	@Column(name = "format", length = 30)
	private String format;

	//ライン幅
	// ── 数値（NUMERIC → BigDecimal）
	@Column(name = "linewidth", precision = 10, scale = 4)
	private BigDecimal linewidth;

	//余白
	@Column(name = "margin", length = 40)
	private String margin;

	//繰り返し回数
	@Column(name = "repeat_count", length = 20)
	private String repeatCount;
	
	// ── 日時（DB の DEFAULT は効かないので Hibernate に入れさせる）
	@CreationTimestamp
	@Column(name = "add_ymd", nullable = false, updatable = false)
	private LocalDateTime addYmd;

	@UpdateTimestamp
	@Column(name = "up_ymd", nullable = false)
	private LocalDateTime upYmd;

}
