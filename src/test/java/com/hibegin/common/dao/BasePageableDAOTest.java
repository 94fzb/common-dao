package com.hibegin.common.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.hibegin.common.dao.dto.PageRequestImpl;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.UUID;

class BasePageableDAOTest {
    static class Article {
        String releaseTime;
    }

    @Test
    void unzonedJdbcTimesKeepTheirServerDateWhenPaged() {
        TimeZone previous = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));
            LocalDateTime value = LocalDateTime.parse("2026-12-26T20:00:00.123");
            Article row = BasePageableDAO.doConvertList(
                    List.of(Map.of("releaseTime", value)), Article.class).get(0);
            assertEquals("2026-12-26 20:00:00.123",
                    ResultValueConvertUtils.formatDate(row.releaseTime, "yyyy-MM-dd HH:mm:ss.SSS"));
            assertEquals(Instant.parse("2026-12-26T12:00:00.123Z").toEpochMilli(),
                    ResultValueConvertUtils.parseDate(row.releaseTime));
        } finally {
            TimeZone.setDefault(previous);
        }
    }

    @Test
    void explicitSourceWorksWithoutDefaultAndSurvivesAnotherDefault() throws Exception {
        DataSourceWrapper previous = DAO.getDefaultDataSource();
        try (InMemoryDatabase first =
                        InMemoryDatabase.open(
                                InMemoryDatabase.h2Properties("first_" + UUID.randomUUID()),
                                false);
                InMemoryDatabase second =
                        InMemoryDatabase.open(
                                InMemoryDatabase.h2Properties("second_" + UUID.randomUUID()),
                                false)) {
            first.update("create table sample(id int primary key, name varchar(32))");
            second.update("create table sample(id int primary key, name varchar(32))");
            first.update("insert into sample values(1, 'first')");
            second.update("insert into sample values(1, 'second')");
            DAO.setDs(null);
            BasePageableDAO dao = new BasePageableDAO(first.dataSource());
            DAO.setDs(second.dataSource());

            var page =
                    dao.queryPageData(
                            "select name from sample order by id",
                            new PageRequestImpl(1L, 10L),
                            new Object[0]);
            assertEquals(1L, page.getTotalElements());
            assertEquals("first", page.getRows().get(0).get("name"));
            dao.execute("update sample set name=? where id=?", "updated", 1);
            assertEquals("updated", first.scalar("select name from sample where id=1"));
            assertEquals("second", second.scalar("select name from sample where id=1"));
        } finally {
            DAO.setDs(previous);
        }
    }
}
