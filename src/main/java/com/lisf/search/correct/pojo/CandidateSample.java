package com.lisf.search.correct.pojo;

/**
 * 候选样本。
 */
public class CandidateSample {

    /**
     * 候选样本的名称
     */
    private String name = null;

    /**
     * 候选样本所属行政区划的编码
     */
    private String adcode = null;

    /**
     * 候选样本的综合分值
     */
    private double score = 0.00D;

    /**
     * 构造方法
     *
     * @param name   候选样本的名称
     * @param adcode 候选样本所属行政区划的编码
     * @param score  候选样本的综合分值
     */
    public CandidateSample(String name, String adcode, double score) {
        this.name = name;
        this.adcode = adcode;
        this.score = score;
    }

    /**
     * 获取候选样本的名称。
     *
     * @return 候选样本的名称
     */
    public String getName() {
        return name;
    }

    /**
     * 获取候选样本所属行政区划的编码。
     *
     * @return 候选样本所属行政区划的编码
     */
    public String getAdcode() {
        return adcode;
    }

    /**
     * 获取候选样本的综合分值。
     *
     * @return 候选样本的综合分值
     */
    public double getScore() {
        return score;
    }

    /**
     * 返回候选样本对象的字符串表示形式。
     *
     * @return 候选样本对象的字符串表示形式
     */
    @Override
    public String toString() {
        return "CandidateSample{" + "name='" + name + '\'' + ", score=" + score + '}';
    }
}
