package com.lisf.search.correct.pojo;

/**
 * 词典匹配类型列表。
 */
public enum LexiconMatchedType {

    FUZZY_MATCH("fuzzy_match"), UNIQUE_MATCH("unique_match");

    /**
     * 词典匹配类型名称
     */
    private String name = null;

    private LexiconMatchedType(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

}
