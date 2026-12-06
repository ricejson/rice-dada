create table if not exists `user` (
    id bigint auto_increment primary key,
    user_account varchar(256) not null,
    user_password varchar(512) not null,
    user_name varchar(256),
    user_avatar varchar(1024),
    user_profile varchar(512),
    user_role varchar(256) not null default 'user',
    create_time datetime not null default CURRENT_TIMESTAMP,
    update_time datetime not null default CURRENT_TIMESTAMP,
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
    update_time datetime not null default CURRENT_TIMESTAMP,
    is_delete tinyint not null default 0
);

create index if not exists idx_app_user_id on `app` (user_id);

create table if not exists `question` (
    id bigint auto_increment primary key,
    question_content text not null,
    app_id bigint not null,
    user_id bigint not null,
    create_time datetime not null default CURRENT_TIMESTAMP,
    update_time datetime not null default CURRENT_TIMESTAMP,
    is_delete tinyint not null default 0,
    live_app_id bigint generated always as (case when is_delete = 0 then app_id else null end),
    constraint uk_question_live_app unique(live_app_id)
);

create index if not exists idx_question_app_id on `question` (app_id);

create index if not exists idx_question_user_id on `question` (user_id);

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
    update_time datetime not null default CURRENT_TIMESTAMP,
    is_delete tinyint not null default 0
);

create index if not exists idx_scoring_result_app_id on `scoring_result` (app_id);

create index if not exists idx_scoring_result_user_id on `scoring_result` (user_id);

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
    update_time datetime not null default CURRENT_TIMESTAMP,
    is_delete tinyint not null default 0
);

create index if not exists idx_user_answer_app_id on `user_answer` (app_id);

create index if not exists idx_user_answer_user_id on `user_answer` (user_id);

create index if not exists idx_app_name on `app` (app_name);
