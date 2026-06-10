package com.lisf.search.correct.pojo;

/**
 * 纠错知识库模型双数组Trie树（DAT）的索引结构。
 */
public class Index4CorrectObject extends AbstractIndexObject {

    /**
     * 在知识库模型中的开始位置数组
     */
    protected int[] from = null;

    /**
     * 在知识库模型中出现的次数数组
     */
    protected int[] length = null;

    /**
     * 构造函数。
     *
     * @param capacity 索引容量
     * @param base     基数组
     * @param check    检查数组
     * @param from     在知识库模型中的开始位置数组
     * @param length   在知识库模型中出现的次数数组
     */
    public Index4CorrectObject(int capacity, int[] base, int[] check, int[] from, int[] length) {
        super(capacity, base, check);
        this.from = from;
        this.length = length;
    }

    /**
     * 获取在知识库模型中的开始位置数组。
     *
     * @return 在知识库模型中的开始位置数组
     */
    public int[] getFrom() {
        return from;
    }

    /**
     * 获取在知识库模型中出现的次数数组。
     *
     * @return 在知识库模型中出现的次数数组
     */
    public int[] getLength() {
        return length;
    }

}
