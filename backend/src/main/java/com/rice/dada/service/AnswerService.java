package com.rice.dada.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rice.dada.model.dto.useranswer.UserAnswerAddRequest;
import com.rice.dada.model.entity.User;
import com.rice.dada.model.entity.UserAnswer;

/** 用户答题服务接口。 */
public interface AnswerService {

    UserAnswer addUserAnswer(UserAnswerAddRequest userAnswerAddRequest, User loginUser);

    UserAnswer getUserAnswerById(long id, User loginUser);

    Page<UserAnswer> listUserAnswerByPage(long current, long pageSize, Long appId, boolean manage, User loginUser);

    void deleteUserAnswer(long id, User loginUser);
}
