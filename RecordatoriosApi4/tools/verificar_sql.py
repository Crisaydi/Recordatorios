"""Verifica con SQLite las consultas críticas del DAO, sin necesitar Android."""
import re, sqlite3, pathlib
root = pathlib.Path(__file__).resolve().parents[1]
s = (root/'app/src/main/java/com/example/recordatorios/datos/BaseRecordatorios.kt').read_text()
queries = re.findall(r'@Query\("([^"\n]+)"\)', s)
db = sqlite3.connect(':memory:')
db.execute('CREATE TABLE recordatorios(id INTEGER PRIMARY KEY, clave TEXT UNIQUE, titulo TEXT, descripcion TEXT, categoria TEXT, prioridad TEXT, completado INTEGER, fecha INTEGER, revision INTEGER, pendiente INTEGER, eliminado INTEGER, errorSincronizacion TEXT)')
db.execute("INSERT INTO recordatorios VALUES(1,'uuid','Prueba',NULL,'Estudio','Alta',0,1000,2,1,0,NULL)")
confirmar = next(q for q in queries if 'SET pendiente = 0' in q)
db.execute(confirmar, {'clave': 'uuid', 'revision': 1})
assert db.execute('SELECT pendiente FROM recordatorios').fetchone()[0] == 1
db.execute(confirmar, {'clave': 'uuid', 'revision': 2})
assert db.execute('SELECT pendiente FROM recordatorios').fetchone()[0] == 0
eliminar = next(q for q in queries if 'SET eliminado = 1' in q)
db.execute(eliminar, {'id': 1})
assert db.execute(queries[0]).fetchall() == []
pendientes = next(q for q in queries if q.endswith('pendiente = 1'))
assert len(db.execute(pendientes).fetchall()) == 1
for query in queries:
 db.execute('EXPLAIN '+query, {'id':1,'clave':'uuid','revision':3,'mensaje':'Error','completado':0})
print(f'OK: {len(queries)} consultas válidas; confirmación por revisión y borrado pendiente comprobados.')
