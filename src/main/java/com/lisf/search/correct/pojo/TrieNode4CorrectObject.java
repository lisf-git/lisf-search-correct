package com.lisf.search.correct.pojo;

/**
 * 纠错知识库模型Trie树的索引结构
 */
public class TrieNode4CorrectObject extends AbstractTrieNodeObject {

    /**
     * 以从树根到当前节点为止为前缀的字符串在知识库模型中的开始位置
     */
    private int from = -1;

    /**
     * 以从树根到当前节点为止为前缀的字符串在知识库模型里出现的频率
     */
    private int length = 1;

    /**
     * 构造方法
     *
     * @param key  当前节点的编码key
     * @param from 以从树根到当前节点为止为前缀的字符串在知识库模型中的开始位置
     */
    public TrieNode4CorrectObject(int key, int from) {
        super(key);
        this.from = from;
    }

    /**
     * 获取以从树根到当前节点为止为前缀的字符串在知识库模型中的开始位置。
     *
     * @return 以从树根到当前节点为止为前缀的字符串在知识库模型中的开始位置
     */
    public int getFrom() {
        return from;
    }

    /**
     * 设置以从树根到当前节点为止为前缀的字符串在知识库模型中的开始位置。
     *
     * @param from 以从树根到当前节点为止为前缀的字符串在知识库模型中的开始位置
     */
    public void setFrom(int from) {
        this.from = from;
    }

    /**
     * 获取以从树根到当前节点为止为前缀的字符串在知识库模型里出现的频率。
     *
     * @return 以从树根到当前节点为止为前缀的字符串在知识库模型里出现的频率
     */
    public int getLength() {
        return length;
    }

    /**
     * 设置以从树根到当前节点为止为前缀的字符串在知识库模型里出现的频率。
     *
     * @param length 以从树根到当前节点为止为前缀的字符串在知识库模型里出现的频率
     */
    public void setLength(int length) {
        this.length = length;
    }

}
