package com.rice.dada.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rice.dada.model.dto.app.AppAddRequest;
import com.rice.dada.model.dto.app.AppReviewRequest;
import com.rice.dada.model.dto.app.AppUpdateRequest;
import com.rice.dada.model.entity.App;
import com.rice.dada.model.entity.User;

/** 应用服务接口。 */
public interface AppService {

    boolean canEditApp(App app, User loginUser);

    App getAppById(long id, User loginUser);

    App getEditableApp(long id, User loginUser);

    Page<App> listAppByPage(long current, long pageSize, String search, Integer appType, boolean mine, boolean manage,
            User loginUser);

    App addApp(AppAddRequest appAddRequest, User loginUser);

    App updateApp(long id, AppUpdateRequest appUpdateRequest, User loginUser);

    void resetAppReview(long id);

    App reviewApp(long id, AppReviewRequest appReviewRequest, User loginUser);

    void deleteApp(long id, User loginUser);
}
