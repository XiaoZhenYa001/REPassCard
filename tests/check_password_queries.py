"""Execute the Room DAO's real SQL against an isolated SQLite fixture."""
import re
import sqlite3
import unittest
from pathlib import Path

DAO = Path(__file__).resolve().parents[1] / "app/src/main/java/com/example/passcard/data/PasswordDao.kt"
DAO_SOURCE = DAO.read_text(encoding="utf-8")
QUERIES = {
    match["method"]: match["multiline"] or match["single"]
    for match in re.finditer(
        r'@Query\((?:"""(?P<multiline>[\s\S]*?)"""|"(?P<single>[^"\n]*)")\)\s*'
        r'(?:suspend\s+)?fun\s+(?P<method>\w+)', DAO_SOURCE
    )
}
FILTER_WHERE = re.search(r'const val PASSWORD_FILTER_WHERE = """(.*?)"""', DAO_SOURCE, flags=re.S)[1]
ORDER_BY = re.search(r'const val PASSWORD_ORDER_BY = """(.*?)"""', DAO_SOURCE, flags=re.S)[1]
SHARED_SEARCH = f"SELECT * FROM passwords {FILTER_WHERE}{ORDER_BY}"
SHARED_COUNT = f"SELECT COUNT(*) FROM passwords {FILTER_WHERE}"
for match in re.finditer(
    r'@Query\(PASSWORD_SEARCH_QUERY(?: \+ "(.*?)")?\)\s*fun (\w+)', DAO_SOURCE
):
    suffix, method = match.groups()
    QUERIES[method] = SHARED_SEARCH + (suffix or "")
QUERIES["countFilteredPasswords"] = SHARED_COUNT

SEARCH_METHODS = ("searchPasswords", "getPagedPasswords")


class PasswordQueriesTest(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(":memory:")
        self.db.execute(
            "CREATE TABLE passwords ("
            "id TEXT, name TEXT, username TEXT, phone TEXT, email TEXT, password TEXT, "
            "category TEXT, note TEXT, createdAt INTEGER DEFAULT 0, updatedAt INTEGER, "
            "deletedAt INTEGER DEFAULT NULL, website TEXT DEFAULT '', customFieldsJson TEXT DEFAULT '[]', isPinned INTEGER DEFAULT 0)"
        )
        self.db.executemany(
            "INSERT INTO passwords (id, name, username, phone, email, password, category, note, createdAt, updatedAt) "
            "VALUES (?, ?, '', '', '', '', ?, '', ?, ?)",
            [(f"recent-{i}", "Recent", "Other", i + 10, i + 100) for i in range(40)] + [
                ("legacy-work", "Example account", "工作", 5, 3),
                ("english-work", "Example personal", " Work ", 4, 2),
                ("old-finance", "Example finance", "Finance", 3, 1),
                ("uncategorized", "No category", " ", 2, 0),
                ("custom-all", "Named All", "All", 1, 0),
            ],
        )

    def tearDown(self):
        self.db.close()

    def query(self, method, *, query="", aliases=("",), filter_category=False, field=None, limit=20, matched_categories=None, sort_order="UPDATED_DESC"):
        sql = QUERIES[method].replace(":categories", ",".join(f":category{i}" for i in range(len(aliases))))
        matched_categories = matched_categories or (query,)
        sql = sql.replace(":matchedCategories", ",".join(f":matched{i}" for i in range(len(matched_categories))))
        params = dict(
            query=query,
            contains=f"%{query}%",
            prefix=f"{query}%",
            filterCategory=filter_category,
            field=field,
            limit=limit,
            sortOrder=sort_order,
        )
        params.update({f"category{i}": value for i, value in enumerate(aliases)})
        params.update({f"matched{i}": value for i, value in enumerate(matched_categories)})
        return [row[0] for row in self.db.execute(sql, params)]

    def test_category_finds_records_outside_recent_preview(self):
        self.assertNotIn("legacy-work", self.query("getRecentPasswords", limit=30))
        self.assertEqual(["legacy-work", "english-work"], self.query("getPasswordsByCategory", aliases=("Work", "工作")))

    def test_search_and_category_are_intersected_in_preview_and_paging(self):
        for method in SEARCH_METHODS:
            for field in (None, "name"):
                with self.subTest(method=method, field=field):
                    self.assertEqual(["legacy-work", "english-work"], self.query(method, query="Example",
                        aliases=("Work", "工作"), filter_category=True, field=field))

    def test_all_and_uncategorized_are_distinct(self):
        self.assertEqual(45, len(self.query("getPagedPasswords")))
        self.assertEqual(["uncategorized"], self.query("getPagedPasswords", filter_category=True))
        self.assertEqual(["custom-all"], self.query("getPagedPasswords", aliases=("All",), filter_category=True))

    def test_empty_category_does_not_fall_back_to_all(self):
        self.assertEqual([], self.query("getPagedPasswords", aliases=("No such category",), filter_category=True))

    def test_preview_limit_does_not_limit_complete_list(self):
        self.assertEqual(20, len(self.query("searchPasswords", query="Recent")))
        self.assertEqual(40, len(self.query("getPagedPasswords", query="Recent")))

    def test_field_search_ignores_other_fields(self):
        for method in SEARCH_METHODS:
            self.assertEqual([], self.query(method, query="Example", field="email"))

    def test_translated_category_labels_are_searchable(self):
        for method in SEARCH_METHODS:
            for field in (None, "category"):
                with self.subTest(method=method, field=field):
                    self.assertEqual(["legacy-work", "english-work"], self.query(method, query="工作",
                        field=field, matched_categories=("Work", "工作")))

    def test_website_domain_matches_raw_urls_in_both_lists(self):
        self.db.execute("UPDATE passwords SET website = ? WHERE id = ?", ("https://www.Example.test/login", "legacy-work"))
        self.db.execute("UPDATE passwords SET note = ? WHERE id = ?", ("example.test", "english-work"))
        for method in SEARCH_METHODS:
            with self.subTest(method=method):
                self.assertEqual(["legacy-work", "english-work"], self.query(method, query="example.test"))
                self.assertEqual(["legacy-work"], self.query(method, query="example.test", field="website"))

    def test_searchable_record_fields(self):
        self.db.execute(
            "UPDATE passwords SET username = ?, phone = ?, email = ?, password = ?, note = ? WHERE id = ?",
            ("loginperson", "1380013", "someone@work.test", "Secure-123", "work account", "legacy-work"),
        )
        for method in SEARCH_METHODS:
            for field, term in (("username", "LOGINPERSON"), ("phone", "1380013"), ("email", "work.test"),
                                ("note", "work account")):
                with self.subTest(method=method, field=field):
                    self.assertEqual(["legacy-work"], self.query(method, query=term, field=field))
                    self.assertEqual(["legacy-work"], self.query(method, query=term))
            with self.subTest(method=method, field="password"):
                self.assertEqual(["legacy-work"], self.query(method, query="Secure-", field="password"))
                self.assertEqual([], self.query(method, query="Secure-"))

    def test_custom_fields_search_ignores_json_keys(self):
        self.db.execute(
            "UPDATE passwords SET customFieldsJson = ? WHERE id = ?",
            ('[{"label":"安全问题","value":"BlueSky42"}]', "legacy-work"),
        )
        self.db.execute(
            "UPDATE passwords SET customFieldsJson = ? WHERE id = ?",
            ("{bad json", "english-work"),
        )
        for method in SEARCH_METHODS:
            self.assertEqual(["legacy-work"], self.query(method, query="BlueSky42"))
            self.assertEqual(["legacy-work"], self.query(method, query="安全问题", field="custom"))
            self.assertEqual([], self.query(method, query="label", field="custom"))
            self.assertEqual([], self.query(method, query="value", field="custom"))

    def test_pin_and_sort_orders_and_filtered_count(self):
        self.db.execute("UPDATE passwords SET isPinned = 1 WHERE id = 'old-finance'")
        self.assertEqual("old-finance", self.query("getPagedPasswords")[0])
        self.assertEqual("old-finance", self.query("getRecentPasswords", limit=5)[0])

        name_sorted = self.query("getPagedPasswords", sort_order="NAME_ASC")
        self.assertEqual("old-finance", name_sorted[0])
        self.assertEqual(["legacy-work", "english-work", "custom-all", "uncategorized"], name_sorted[1:5])

        created_sorted = self.query("getPagedPasswords", sort_order="CREATED_DESC")
        self.assertEqual("old-finance", created_sorted[0])
        self.assertEqual("recent-39", created_sorted[1])

        self.assertEqual(
            [40],
            self.query("countFilteredPasswords", query="Recent"),
        )
        self.assertEqual(
            [2],
            self.query("countFilteredPasswords", query="Example", aliases=("Work", "工作"), filter_category=True),
        )

    def test_trashed_items_are_excluded_from_active_queries_and_duplicate_checks(self):
        self.db.execute("UPDATE passwords SET password = 'SharedPassword!23' WHERE id IN ('legacy-work', 'english-work', 'old-finance')")
        self.db.execute("UPDATE passwords SET deletedAt = 1000 WHERE id = 'legacy-work'")

        self.assertNotIn("legacy-work", self.query("getPagedPasswords"))
        self.assertNotIn("legacy-work", self.query("searchPasswords", query="Example"))
        self.assertNotIn("legacy-work", self.query("getPasswordsByCategory", aliases=("Work", "工作")))
        self.assertEqual([44], self.query("countFilteredPasswords"))

        trashed_ids = [row[0] for row in self.db.execute(QUERIES["observeTrashedPasswords"])]
        self.assertEqual(["legacy-work"], trashed_ids)
        self.assertEqual([1], [row[0] for row in self.db.execute(QUERIES["getTrashedPasswordCount"])])

        dup_sql = QUERIES["findDuplicatePasswordNames"]
        dup_names = [
            row[0]
            for row in self.db.execute(dup_sql, {"password": "SharedPassword!23", "excludeId": "old-finance"})
        ]
        self.assertEqual(["Example personal"], dup_names)

        expired = [
            row[0]
            for row in self.db.execute(QUERIES["getExpiredTrashedIds"], {"cutoffMillis": 1000})
        ]
        self.assertEqual(["legacy-work"], expired)
        not_expired = [
            row[0]
            for row in self.db.execute(QUERIES["getExpiredTrashedIds"], {"cutoffMillis": 999})
        ]
        self.assertEqual([], not_expired)


if __name__ == "__main__":
    unittest.main(verbosity=2)
