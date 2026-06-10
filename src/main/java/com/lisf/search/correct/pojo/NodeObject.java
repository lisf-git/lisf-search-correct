package com.lisf.search.correct.pojo;

/**
 * 知识库模型的匹配节点对象。
 *
 * @author lisf
 */
public class NodeObject {

    /**
     * 下一个匹配位置
     */
    private int offset = -1;

    /**
     * 知识库模型的匹配编码，即使用双数组Trie树编码成功后对应from、length数组的下标位置
     */
    private int index = -1;

    /**
     * 下一个节点
     */
    private NodeObject next = null;

    /**
     * 构造方法
     *
     * @param offset 下一个匹配位置
     * @param index 知识库模型的匹配编码，即使用双数组Trie树编码成功后对应from、length数组的下标位置
     */
    public NodeObject(int offset, int index) {
        this.offset = offset;
        this.index = index;
    }

    /**
     * 获取下一个节点。
     *
     * @return 下一个节点
     */
    public NodeObject getNext() {
        return next;
    }

    /**
     * 设置下一个节点。
     *
     * @param next 下一个节点
     */
    public void setNext(NodeObject next) {
        this.next = next;
    }

    /**
     * 获取下一个匹配位置。
     *
     * @return 下一个匹配位置
     */
    public int getOffset() {
        return offset;
    }

    /**
     * 获取知识库模型的匹配编码。
     *
     * @return 知识库模型的匹配编码
     */
    public int getIndex() {
        return index;
    }

}
