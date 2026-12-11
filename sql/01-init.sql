-- MySQL 8.4: create database and initialize all five tables. No demo passwords/data.
create database if not exists rice_dada character set utf8mb4 collate utf8mb4_unicode_ci;
use rice_dada;

create table if not exists `user` (
    id bigint auto_increment primary key,
    user_account varchar(256) not null,
    user_password varchar(512) not null,
    user_name varchar(256),
    user_avatar varchar(1024),
    user_profile varchar(512),
    user_role varchar(256) not null default 'user',
    create_time datetime not null default CURRENT_TIMESTAMP,
    update_time datetime not null default CURRENT_TIMESTAMP on update CURRENT_TIMESTAMP,
    is_delete tinyint not null default 0,
    constraint uk_user_account unique(user_account)
);

create table if not exists `app` (
    id bigint auto_increment primary key,
    app_name varchar(128) not null,
    app_desc varchar(2048),
    app_icon varchar(1024),
    app_type tinyint not null default 0,
    scoring_strategy tinyint not null default 0,
    review_status int not null default 0,
    review_message varchar(512),
    reviewer_id bigint,
    review_time datetime,
    user_id bigint not null,
    create_time datetime not null default CURRENT_TIMESTAMP,
    update_time datetime not null default CURRENT_TIMESTAMP on update CURRENT_TIMESTAMP,
    is_delete tinyint not null default 0,
    index idx_app_user_id (user_id),
    index idx_app_name (app_name)
);

create table if not exists `question` (
    id bigint auto_increment primary key,
    question_content text not null,
    app_id bigint not null,
    user_id bigint not null,
    create_time datetime not null default CURRENT_TIMESTAMP,
    update_time datetime not null default CURRENT_TIMESTAMP on update CURRENT_TIMESTAMP,
    is_delete tinyint not null default 0,
    live_app_id bigint generated always as (case when is_delete = 0 then app_id else null end) stored,
    constraint uk_question_live_app unique(live_app_id),
    index idx_question_app_id (app_id),
    index idx_question_user_id (user_id)
);

create table if not exists `scoring_result` (
    id bigint auto_increment primary key,
    result_name varchar(128) not null,
    result_desc text,
    result_picture varchar(1024),
    result_prop varchar(128),
    result_score_range int,
    app_id bigint not null,
    user_id bigint not null,
    create_time datetime not null default CURRENT_TIMESTAMP,
    update_time datetime not null default CURRENT_TIMESTAMP on update CURRENT_TIMESTAMP,
    is_delete tinyint not null default 0,
    index idx_scoring_result_app_id (app_id),
    index idx_scoring_result_user_id (user_id)
);

create table if not exists `user_answer` (
    id bigint auto_increment primary key,
    app_id bigint not null,
    app_type tinyint not null default 0,
    scoring_strategy tinyint not null default 0,
    choices text not null,
    result_id bigint,
    result_name varchar(128) not null,
    result_desc text,
    result_picture varchar(1024),
    result_score int,
    user_id bigint not null,
    create_time datetime not null default CURRENT_TIMESTAMP,
    update_time datetime not null default CURRENT_TIMESTAMP on update CURRENT_TIMESTAMP,
    is_delete tinyint not null default 0,
    index idx_user_answer_app_id (app_id),
    index idx_user_answer_user_id (user_id)
);

create table if not exists `user_answer_0` (
                                             id bigint auto_increment primary key,
                                             app_id bigint not null,
                                             app_type tinyint not null default 0,
                                             scoring_strategy tinyint not null default 0,
                                             choices text not null,
                                             result_id bigint,
                                             result_name varchar(128) not null,
    result_desc text,
    result_picture varchar(1024),
    result_score int,
    user_id bigint not null,
    create_time datetime not null default CURRENT_TIMESTAMP,
    update_time datetime not null default CURRENT_TIMESTAMP on update CURRENT_TIMESTAMP,
    is_delete tinyint not null default 0,
    index idx_user_answer_app_id (app_id),
    index idx_user_answer_user_id (user_id)
    );

create table if not exists `user_answer_1` (
                                               id bigint auto_increment primary key,
                                               app_id bigint not null,
                                               app_type tinyint not null default 0,
                                               scoring_strategy tinyint not null default 0,
                                               choices text not null,
                                               result_id bigint,
                                               result_name varchar(128) not null,
    result_desc text,
    result_picture varchar(1024),
    result_score int,
    user_id bigint not null,
    create_time datetime not null default CURRENT_TIMESTAMP,
    update_time datetime not null default CURRENT_TIMESTAMP on update CURRENT_TIMESTAMP,
    is_delete tinyint not null default 0,
    index idx_user_answer_app_id (app_id),
    index idx_user_answer_user_id (user_id)
    );
