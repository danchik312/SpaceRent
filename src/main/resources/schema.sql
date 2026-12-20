CREATE TABLE IF NOT EXISTS buildings(
 id varchar(20) primary key, kind varchar(16) not null check(kind in ('Residential','Commercial','School')),
 address varchar(120) not null, floors int check(floors>0), area double precision check(area>0),
 built int check(built>0), capacity int check(capacity>0), details varchar(100) not null);
CREATE TABLE IF NOT EXISTS spaces(
 id int primary key check(id>0), building varchar(20) references buildings(id),
 unit int check(unit>0), level_no int check(level_no>0), area double precision check(area>0),
 rent decimal(12,2) check(rent>0), unique(building,unit));
CREATE TABLE IF NOT EXISTS tenants(
 id varchar(20) primary key, name varchar(100), phone varchar(40), email varchar(100), workplace varchar(100));
CREATE TABLE IF NOT EXISTS managers(id varchar(20) primary key, name varchar(100));
CREATE TABLE IF NOT EXISTS requests(
 id varchar(20) primary key, tenant varchar(20) references tenants(id), space int references spaces(id),
 manager varchar(20) references managers(id), started date, purpose varchar(100), months int check(months>0), rent decimal(12,2) check(rent>0),
 status varchar(20) check(status in ('Pending','Approved','Rejected','Cancelled')));
CREATE TABLE IF NOT EXISTS contracts(
 id varchar(20) primary key, tenant varchar(20) references tenants(id), space int references spaces(id),
 started date, months int check(months>0), rent decimal(12,2) check(rent>0));
CREATE TABLE IF NOT EXISTS setup(id int primary key);

ALTER TABLE requests ADD COLUMN IF NOT EXISTS passport VARCHAR(24);
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS passport VARCHAR(24);
CREATE TABLE IF NOT EXISTS staff_login(
 manager_id varchar(20) primary key references managers(id) on delete cascade,
 password_hash varchar(100) not null);
CREATE TABLE IF NOT EXISTS routing(id int primary key, last_manager varchar(20));
