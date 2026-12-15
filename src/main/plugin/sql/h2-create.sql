---- CREATE TABLE sessions (
--  key varchar(255) NOT NULL,
--  value varchar(255),
--  UNIQUE (key),
--  PRIMARY KEY (key)
--);

CREATE TABLE version (
  id IDENTITY,
  name varchar(255) NOT NULL,
  version int(5) NOT NULL,
  UNIQUE (id),
  PRIMARY KEY (id)
);

-- Bevor wir Daten speichern koennen, muessen wir ein COMMIT machen
COMMIT;

INSERT INTO version (name,version) values ('mashup_db',2);

COMMIT;