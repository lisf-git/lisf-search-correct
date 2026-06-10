package com.lisf.search.correct.pojo;

/**
 * 知识库模型中的关键词内容对象。
 *
 * @author lisf
 */
public class KeywordsContentObject extends TopPOIContentObject {

    /**
     * 知识库模型中的关键词
     */
    private String keywords = null;

    /**
     * 构造方法
     *
     * @param keywords 知识库模型中的关键词
     * @param content  知识库模型中与关键词相关的内容对象
     */
    public KeywordsContentObject(String keywords, TopPOIContentObject content) {
        super(content.getId(), content.getAdcode(), content.getTopType(), content.getScore());
        this.keywords = keywords;
    }

    /**
     * 获取知识库模型中的关键词。
     *
     * @return 知识库模型中的关键词
     */
    public String getKeywords() {
        return keywords;
    }

    /**
     * 获取知识库模型中与关键词相关的内容对象。
     *
     * @return 知识库模型中与关键词相关的内容对象
     */
    public TopPOIContentObject getContent() {
        return new TopPOIContentObject(super.getId(), super.getAdcode(), super.getTopType(), super.getScore());
    }

}
