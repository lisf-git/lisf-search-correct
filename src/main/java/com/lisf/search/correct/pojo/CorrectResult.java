package com.lisf.search.correct.pojo;

import com.lisf.search.pojo.TopPOI;

import java.util.ArrayList;
import java.util.List;

/**
 * 纠错结果。
 *
 * @author lisf
 */
public class CorrectResult {

    /**
     * 空纠错列表
     */
    public static final List<CandidateSample> CORRECTIONS_EMPTY = new ArrayList<CandidateSample>(0);

    /**
     * 空头条列表
     */
    public static final TopPOI[] TOPS_EMPTY = new TopPOI[0];

    /**
     * 纠错结果列表
     */
    private List<CandidateSample> corrections = null;

    /**
     * 用于纠错投票的头条列表
     */
    private TopPOI[] tops = null;

    /**
     * 获取纠错结果列表。
     *
     * @return 纠错结果列表
     */
    public List<CandidateSample> getCorrections() {
        return corrections;
    }

    /**
     * 设置纠错结果列表。
     *
     * @param corrections 纠错结果列表
     */
    public void setCorrections(List<CandidateSample> corrections) {
        this.corrections = corrections;
    }

    /**
     * 获取用于纠错投票的头条列表。
     *
     * @return 用于纠错投票的头条列表
     */
    public TopPOI[] getTops() {
        return tops;
    }

    /**
     * 设置用于纠错投票的头条列表。
     *
     * @param tops 用于纠错投票的头条列表
     */
    public void setTops(TopPOI[] tops) {
        this.tops = tops;
    }

}
