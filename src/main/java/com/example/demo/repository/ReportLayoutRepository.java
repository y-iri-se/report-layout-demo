package com.example.demo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.demo.entity.ReportLayout;
import com.example.demo.entity.ReportLayoutId;

public interface ReportLayoutRepository
		extends JpaRepository<ReportLayout, ReportLayoutId> {

	// 帳票IDを指定して、行番号の順に取得する（メソッド名から SQL が自動で作られる）
	List<ReportLayout> findByReportIdOrderByLineNoAsc(String reportId);

	// プルダウン用：登録されている帳票IDの一覧（重複なし・昇順）
	@Query("SELECT DISTINCT r.reportId FROM ReportLayout r ORDER BY r.reportId")
	List<String> findReportIds();

	@Query("DELETE FROM ReportLayout r WHERE r.reportId = :reportId")
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	// 帳票の行をまとめて削除する 戻り値をintにすると件数が返る
	int deleteAllByReportId(@Param("reportId") String reportId);

	/**
	 * 一番大きい帳票ID（採番用）
	 */
	@Query("SELECT MAX(r.reportId) FROM ReportLayout r ")
	String findMaxReportId();
}