package com.rice.dada.config;

import com.rice.dada.mapper.AppMapper;
import com.rice.dada.model.dto.app.AppAddRequest;
import com.rice.dada.model.dto.question.QuestionAddRequest;
import com.rice.dada.model.dto.question.QuestionContentDTO;
import com.rice.dada.model.dto.question.QuestionOptionDTO;
import com.rice.dada.model.dto.scoringresult.ScoringResultAddRequest;
import com.rice.dada.model.entity.App;
import com.rice.dada.model.entity.User;
import com.rice.dada.service.AppService;
import com.rice.dada.service.QuestionService;
import com.rice.dada.service.ScoringService;
import com.rice.dada.service.UserService;
import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** 仅在本地模式首次启动时初始化示例数据。 */
@Component
@Profile("local")
@Order(1)
public class DemoSeed implements CommandLineRunner {
    @Resource
    private JdbcTemplate jdbcTemplate;

    @Resource
    private UserService userService;

    @Resource
    private AppService appService;

    @Resource
    private AppMapper appMapper;

    @Resource
    private QuestionService questionService;

    @Resource
    private ScoringService scoringService;

    @Override
    public void run(String... args) {
        String sql = "select count(*) from `user` where user_account='demo_user'";
        Integer demoUserCount = jdbcTemplate.queryForObject(sql, Integer.class);
        if (demoUserCount > 0) {
            return;
        }
        User loginUser = userService.addUser("demo_user", "User123456", "好奇的米饭", "user");
        createPersonalityApp(loginUser);
        createTriviaApp(loginUser);
        createJavaApp(loginUser);
    }

    private void createPersonalityApp(User loginUser) {
        String appDesc = "独处充电，还是在人群中闪闪发光？用几个小问题，发现属于你的能量补给方式。";
        App app = createApp("你的能量，来自哪里？", appDesc, 1, loginUser);
        List<QuestionContentDTO> questionContentList = new ArrayList<>();
        QuestionContentDTO firstQuestion = createQuestion("忙碌一周后，你更想怎样度过周末？",
                createOption("A", "约上朋友，一起去探索新地方", null, "E"), createOption("B", "留一点时间给自己，好好休息", null, "I"));
        questionContentList.add(firstQuestion);
        QuestionContentDTO secondQuestion = createQuestion("面对一个新的想法，你通常会？",
                createOption("A", "找人聊聊，在讨论中获得灵感", null, "E"), createOption("B", "独自琢磨，想清楚再分享", null, "I"));
        questionContentList.add(secondQuestion);
        QuestionContentDTO thirdQuestion = createQuestion("参加聚会后，你的感受更接近？",
                createOption("A", "意犹未尽，还想再聊一会儿", null, "E"), createOption("B", "很开心，现在想安静待一会儿", null, "I"));
        questionContentList.add(thirdQuestion);
        saveQuestions(app, questionContentList, loginUser);
        saveScoringResult(app, "向外生长的向日葵", "交流与连接为你充电。你善于在互动中发现灵感，也能把快乐分享给身边的人。", null, List.of("E"), loginUser);
        saveScoringResult(app, "静静发光的月亮", "独处是你的能量补给站。你享受深入思考，也珍惜那些安静却充实的时光。", null, List.of("I"), loginUser);
        publish(app);
    }

    private void createTriviaApp(User loginUser) {
        String appDesc = "习以为常的生活里，藏着多少意想不到的答案？来看看你的生活知识储备。";
        App app = createApp("生活冷知识挑战", appDesc, 0, loginUser);
        List<QuestionContentDTO> questionContentList = new ArrayList<>();
        QuestionContentDTO firstQuestion = createQuestion("在标准大气压下，水的沸点约为？", createOption("A", "100°C", 1, null),
                createOption("B", "80°C", 0, null));
        questionContentList.add(firstQuestion);
        QuestionContentDTO secondQuestion = createQuestion("以下哪一种动物属于哺乳动物？", createOption("A", "鲨鱼", 0, null),
                createOption("B", "海豚", 1, null));
        questionContentList.add(secondQuestion);
        QuestionContentDTO thirdQuestion = createQuestion("地球绕太阳公转一周大约需要？", createOption("A", "一天", 0, null),
                createOption("B", "一年", 1, null));
        questionContentList.add(thirdQuestion);
        saveQuestions(app, questionContentList, loginUser);
        saveScoreRules(app, loginUser);
        publish(app);
    }

    private void createJavaApp(User loginUser) {
        String appDesc = "从基础语法到常见概念，用一次轻量问答检查你的 Java 基础，温故也知新。";
        App app = createApp("你有多了解 Java？", appDesc, 0, loginUser);
        List<QuestionContentDTO> questionContentList = new ArrayList<>();
        QuestionContentDTO firstQuestion = createQuestion("Java 中用于继承类的关键字是？", createOption("A", "extends", 1, null),
                createOption("B", "implements", 0, null));
        questionContentList.add(firstQuestion);
        QuestionContentDTO secondQuestion = createQuestion("以下哪种集合保证元素不重复？", createOption("A", "List", 0, null),
                createOption("B", "Set", 1, null));
        questionContentList.add(secondQuestion);
        QuestionContentDTO thirdQuestion = createQuestion("String 在 Java 中是否可变？", createOption("A", "不可变", 1, null),
                createOption("B", "可变", 0, null));
        questionContentList.add(thirdQuestion);
        saveQuestions(app, questionContentList, loginUser);
        saveScoreRules(app, loginUser);
        publish(app);
    }

    private App createApp(String appName, String appDesc, int appType, User loginUser) {
        AppAddRequest appAddRequest = new AppAddRequest();
        appAddRequest.setAppName(appName);
        appAddRequest.setAppDesc(appDesc);
        appAddRequest.setAppIcon("");
        appAddRequest.setAppType(appType);
        appAddRequest.setScoringStrategy(0);
        App app = appService.addApp(appAddRequest, loginUser);
        return app;
    }

    private QuestionContentDTO createQuestion(String title, QuestionOptionDTO... options) {
        List<QuestionOptionDTO> optionList = Arrays.asList(options);
        QuestionContentDTO questionContent = new QuestionContentDTO();
        questionContent.setTitle(title);
        questionContent.setOptions(optionList);
        return questionContent;
    }

    private QuestionOptionDTO createOption(String key, String value, Integer score, String prop) {
        QuestionOptionDTO questionOption = new QuestionOptionDTO();
        questionOption.setKey(key);
        questionOption.setValue(value);
        questionOption.setScore(score);
        questionOption.setProp(prop);
        return questionOption;
    }

    private void saveQuestions(App app, List<QuestionContentDTO> questionContentList, User loginUser) {
        QuestionAddRequest questionAddRequest = new QuestionAddRequest();
        questionAddRequest.setAppId(app.getId());
        questionAddRequest.setQuestionContent(questionContentList);
        questionService.saveQuestion(null, questionAddRequest, loginUser);
    }

    private void saveScoringResult(App app, String resultName, String resultDesc, Integer resultScoreRange,
            List<String> resultPropList, User loginUser) {
        ScoringResultAddRequest scoringResultAddRequest = new ScoringResultAddRequest();
        scoringResultAddRequest.setAppId(app.getId());
        scoringResultAddRequest.setResultName(resultName);
        scoringResultAddRequest.setResultDesc(resultDesc);
        scoringResultAddRequest.setResultPicture("");
        scoringResultAddRequest.setResultScoreRange(resultScoreRange);
        scoringResultAddRequest.setResultProp(resultPropList);
        scoringService.saveScoringResult(null, scoringResultAddRequest, loginUser);
    }

    private void saveScoreRules(App app, User loginUser) {
        List<String> resultPropList = List.of();
        saveScoringResult(app, "探索新手", "好奇心是最好的起点，每一个新知识都值得收藏。", 0, resultPropList, loginUser);
        saveScoringResult(app, "知识达人", "你的知识储备相当不错，继续保持这份探索欲！", 2, resultPropList, loginUser);
        saveScoringResult(app, "满分探索家", "全部答对！熟悉的小问题里，也有认真思考的光芒。", 3, resultPropList, loginUser);
    }

    private void publish(App app) {
        App savedApp = appMapper.selectById(app.getId());
        savedApp.setReviewStatus(1);
        appMapper.updateById(savedApp);
    }
}
