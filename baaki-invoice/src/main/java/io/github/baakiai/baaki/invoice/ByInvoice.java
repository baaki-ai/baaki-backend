package io.github.baakiai.baaki.invoice;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.SimplePropertyRowMapper;

/** Groups rows by their invoice_id column, and keeps their order. */
class ByInvoice<T> implements ResultSetExtractor<Map<UUID, List<T>>> {

    private final RowMapper<T> rows;

    ByInvoice(Class<T> type) {
        rows = new SimplePropertyRowMapper<>(type);
    }

    @Override
    public Map<UUID, List<T>> extractData(ResultSet found) throws SQLException {
        Map<UUID, List<T>> groups = new HashMap<>();
        while (found.next()) {
            groups.computeIfAbsent(found.getObject("invoice_id", UUID.class), id -> new ArrayList<>())
                .add(rows.mapRow(found, found.getRow()));
        }
        return groups;
    }
}
