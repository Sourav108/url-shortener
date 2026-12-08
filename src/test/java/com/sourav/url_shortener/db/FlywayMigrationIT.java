package com.sourav.url_shortener.db;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import com.sourav.url_shortener.TestcontainersConfiguration;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class FlywayMigrationIT {

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void createsShortUrlTableWithExpectedColumns() {
		List<Map<String, Object>> columns = jdbcTemplate.queryForList("""
				SELECT column_name AS name, column_type AS type, is_nullable AS nullable,
				       collation_name AS collation
				FROM information_schema.columns
				WHERE table_schema = DATABASE() AND table_name = 'short_url'
				ORDER BY ordinal_position
				""");

		assertThat(columns).extracting(c -> c.get("name"))
				.containsExactly("id", "short_code", "original_url", "created_at");
		assertThat(columns).extracting(c -> c.get("nullable")).containsOnly("NO");

		Map<String, Object> shortCode = columns.get(1);
		assertThat(shortCode.get("type")).isEqualTo("varchar(7)");
		assertThat(shortCode.get("collation")).isEqualTo("utf8mb4_bin");
		assertThat(columns.get(2).get("type")).isEqualTo("varchar(2048)");
		assertThat(columns.get(3).get("type")).isEqualTo("timestamp(6)");
	}

	@Test
	void tableAndUrlColumnUseUtf8mb4() {
		String tableCollation = jdbcTemplate.queryForObject("""
				SELECT table_collation FROM information_schema.tables
				WHERE table_schema = DATABASE() AND table_name = 'short_url'
				""", String.class);
		String urlCharset = jdbcTemplate.queryForObject("""
				SELECT character_set_name FROM information_schema.columns
				WHERE table_schema = DATABASE() AND table_name = 'short_url'
				  AND column_name = 'original_url'
				""", String.class);

		assertThat(tableCollation).startsWith("utf8mb4_");
		assertThat(urlCharset).isEqualTo("utf8mb4");
	}

	@Test
	void shortCodeHasUniqueIndex() {
		Integer nonUnique = jdbcTemplate.queryForObject("""
				SELECT MAX(non_unique) FROM information_schema.statistics
				WHERE table_schema = DATABASE() AND table_name = 'short_url'
				  AND index_name = 'uk_short_url_short_code' AND column_name = 'short_code'
				""", Integer.class);

		assertThat(nonUnique).isZero();
	}

}
