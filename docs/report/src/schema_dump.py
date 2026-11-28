"""Dump table/column/key metadata from the live schema to schema.json (used by ER diagrams and the data dictionary)."""
import subprocess, json, os
def q(sql):
    out = subprocess.run(['mysql', '-uroot', '-proot', '-N', '-B', '-e', sql], capture_output=True, text=True, check=True).stdout
    return [line.split('\t') for line in out.strip().split('\n') if line]
tables = [r[0] for r in q("SELECT table_name FROM information_schema.tables WHERE table_schema='school_portal' AND table_type='BASE TABLE' ORDER BY create_time, table_name")]
cols = q("""SELECT table_name, column_name, column_type, is_nullable, column_key, IFNULL(column_default,''), extra, ordinal_position
            FROM information_schema.columns WHERE table_schema='school_portal' ORDER BY table_name, ordinal_position""")
fks = q("""SELECT k.table_name, k.column_name, k.referenced_table_name, k.referenced_column_name, k.constraint_name, r.delete_rule
           FROM information_schema.key_column_usage k JOIN information_schema.referential_constraints r
             ON r.constraint_name = k.constraint_name AND r.constraint_schema = k.table_schema
           WHERE k.table_schema='school_portal' AND k.referenced_table_name IS NOT NULL""")
uniq = q("""SELECT table_name, index_name, GROUP_CONCAT(column_name ORDER BY seq_in_index) FROM information_schema.statistics
            WHERE table_schema='school_portal' AND non_unique=0 AND index_name<>'PRIMARY' GROUP BY table_name, index_name""")
idx = q("""SELECT table_name, index_name, GROUP_CONCAT(column_name ORDER BY seq_in_index) FROM information_schema.statistics
           WHERE table_schema='school_portal' AND non_unique=1 GROUP BY table_name, index_name""")
checks = q("SELECT table_name, constraint_name, check_clause FROM information_schema.check_constraints WHERE constraint_schema='school_portal'")
counts = {t: int(q(f"SELECT COUNT(*) FROM school_portal.{t}")[0][0]) for t in tables}
data = {'tables': tables, 'columns': {}, 'fks': fks, 'unique': uniq, 'index': idx, 'checks': checks, 'counts': counts}
for t, c, ty, nul, key, d, ex, pos in cols:
    data['columns'].setdefault(t, []).append(dict(name=c, type=ty, null=nul, key=key, default=d, extra=ex))
json.dump(data, open(os.path.join(os.path.dirname(__file__), 'schema.json'), 'w'), indent=1)
print(len(tables), 'tables', len(fks), 'FKs', len(uniq), 'unique', len(checks), 'checks')
