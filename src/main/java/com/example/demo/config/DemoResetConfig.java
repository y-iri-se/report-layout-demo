package com.example.demo.config;

import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * デモ用：起動するたびに DB を作り直し、サンプルデータの状態に戻す
 *  ・面接官などが何を登録・削除しても、再起動すれば元どおりになる
 *  ・demo プロファイルのときだけ動く（ローカルの作業用 DB は消さない）
 *
 *  仕組み
 *  ・Spring Boot は起動時に Flyway の migrate（足りない SQL を流す）を自動で行う
 *  ・その「起動時に何をするか」は FlywayMigrationStrategy という部品で差し替えられる
 *  ・ここで「clean（全部消す）→ migrate（V1, V2 … V100 を最初から流す）」に差し替える
 *    （clean は application-demo.properties で demo のときだけ許可している）
 *
 *  ⚠ demo で起動するときは、DB_URL が Docker 用の DB を指していることを必ず確認する
 *    （作業用の sampledb に向けると、中身が全部消える）
 */
@Configuration
@Profile("demo") // demo プロファイルのときだけ、このクラスを使う
public class DemoResetConfig {

	@Bean
	public FlywayMigrationStrategy cleanAndMigrate() {
		return flyway -> {
			flyway.clean(); // 全部消す
			flyway.migrate(); // テーブル作成とサンプルデータを最初から流す
		};
	}
}
