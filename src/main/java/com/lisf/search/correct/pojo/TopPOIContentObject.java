package com.lisf.search.correct.pojo;

import com.lisf.search.pojo.TopPOIType;

/**
 * 头条兴趣点数据的内容对象。
 *
 * @author lisf
 */
public class TopPOIContentObject {

    /**
     * 兴趣点ID
     */
    private String id = null;

    /**
     * 兴趣点所属行政区划的编码
     */
    private String adcode = null;

    /**
     * 兴趣点所属头条类型
     */
    private TopPOIType topType = null;

    /**
     * 兴趣点的综合分值
     */
    private double score = 0.00D;

    /**
     * 构造方法
     *
     * @param id      兴趣点ID
     * @param adcode  兴趣点所属行政区划的编码
     * @param topType 兴趣点所属头条类型
     * @param score   兴趣点的综合分值
     */
    public TopPOIContentObject(String id, String adcode, TopPOIType topType, double score) {
        this.id = id;
        this.adcode = adcode;
        this.topType = topType;
        this.score = score;
    }

    /**
     * 获取兴趣点ID。
     *
     * @return 兴趣点ID
     */
    public String getId() {
        return id;
    }

    /**
     * 设置兴趣点ID。
     *
     * @param id 兴趣点ID
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * 获取兴趣点所属行政区划的编码。
     *
     * @return 兴趣点所属行政区划的编码
     */
    public String getAdcode() {
        return adcode;
    }

    /**
     * 设置兴趣点所属行政区划的编码。
     *
     * @param adcode 兴趣点所属行政区划的编码
     */
    public void setAdcode(String adcode) {
        this.adcode = adcode;
    }

    /**
     * 获取兴趣点所属头条类型。
     *
     * @return 兴趣点所属头条类型
     */
    public TopPOIType getTopType() {
        return topType;
    }

    /**
     * 设置兴趣点所属头条类型。
     *
     * @param topType 兴趣点所属头条类型
     */
    public void setTopType(TopPOIType topType) {
        this.topType = topType;
    }

    /**
     * 获取兴趣点的综合分值。
     *
     * @return 兴趣点的综合分值
     */
    public double getScore() {
        return score;
    }

    /**
     * 设置兴趣点的综合分值。
     *
     * @param score 兴趣点的综合分值
     */
    public void setScore(double score) {
        this.score = score;
    }

}
