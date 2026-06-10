package com.lisf.search.correct.pojo;

import com.lisf.search.pojo.MatchedType;

/**
 * 知识库模型的召回范围对象。
 *
 * @author lisf
 */
public class RangeObject {

    /**
     * 匹配知识库模型的开始位置
     */
    private int from = -1;

    /**
     * 匹配知识库模型的召回长度
     */
    private int length = -1;

    /**
     * 匹配类型
     */
    private MatchedType type = null;

    /**
     * 下一个召回范围
     */
    private RangeObject next = null;

    /**
     * 构造方法
     *
     * @param from   匹配知识库模型的开始位置
     * @param length 匹配知识库模型的召回长度
     */
    public RangeObject(int from, int length) {
        this.from = from;
        this.length = length;
    }

    /**
     * 获取匹配知识库模型的开始位置。
     *
     * @return 匹配知识库模型的开始位置
     */
    public int getFrom() {
        return from;
    }

    /**
     * 设置匹配知识库模型的开始位置。
     *
     * @param from 匹配知识库模型的开始位置
     */
    public void setFrom(int from) {
        this.from = from;
    }

    /**
     * 获取匹配知识库模型的召回长度。
     *
     * @return 匹配知识库模型的召回长度
     */
    public int getLength() {
        return length;
    }

    /**
     * 设置匹配知识库模型的召回长度。
     *
     * @param length 匹配知识库模型的召回长度
     */
    public void setLength(int length) {
        this.length = length;
    }

    /**
     * 获取匹配类型。
     *
     * @return 匹配类型
     */
    public MatchedType getType() {
        return type;
    }

    /**
     * 设置匹配类型。
     *
     * @param type 匹配类型
     */
    public void setType(MatchedType type) {
        this.type = type;
    }

    /**
     * 获取下一个召回范围。
     *
     * @return 下一个召回范围
     */
    public RangeObject getNext() {
        return next;
    }

    /**
     * 设置下一个召回范围。
     *
     * @param next 下一个召回范围
     */
    public void setNext(RangeObject next) {
        this.next = next;
    }

}
