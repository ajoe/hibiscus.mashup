---- CREATE TABLE sessions (
--	key varchar(255) NOT NULL,
--	, value varchar(255) NOT NULL,
--	, UNIQUE (id),
--	, PRIMARY KEY (id)
--) ENGINE=InnoDB;

CREATE TABLE version (
	id int(10) AUTO_INCREMENT
	, name VARCHAR(255) NOT NULL
	, version int(10) NOT NULL
	, UNIQUE (id)
	, PRIMARY KEY (id)
) ENGINE=InnoDB;

-- Bevor wir Daten speichern koennen, muessen wir ein COMMIT machen
COMMIT;

INSERT INTO version (name,version) values ('mashup_db',2);

COMMIT;
