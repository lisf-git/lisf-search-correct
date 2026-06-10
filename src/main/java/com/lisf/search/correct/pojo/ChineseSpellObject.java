package com.lisf.search.correct.pojo;

/**
 * 汉字拼音对象。
 *
 * @author lisf
 */
public class ChineseSpellObject {

    /**
     * 汉字字符
     */
    private char chinese = '\u0000';

    /**
     * 汉字对应的拼音
     */
    private String spell = null;

    /**
     * 汉字在知识库模型中出现的次数
     */
    private int frequency = 0;

    /**
     * 构造方法
     *
     * @param chinese 汉字字符
     * @param spell 汉字对应的拼音
     * @param frequency 汉字在知识库模型中出现的次数
     */
    public ChineseSpellObject(char chinese, String spell, int frequency) {
        this.chinese = chinese;
        this.spell = spell;
        this.frequency = frequency;
    }

    /**
     * 获取汉字字符。
     *
     * @return 汉字字符
     */
    public char getChinese() {
        return chinese;
    }

    /**
     * 获取汉字对应的拼音。
     *
     * @return 汉字对应的拼音
     */
    public String getSpell() {
        return spell;
    }

    /**
     * 获取汉字在知识库模型中出现的次数。
     *
     * @return 汉字在知识库模型中出现的次数
     */
    public int getFrequency() {
        return frequency;
    }

}
