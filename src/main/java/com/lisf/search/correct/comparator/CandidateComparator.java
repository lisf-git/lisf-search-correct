package com.lisf.search.correct.comparator;

import com.lisf.search.correct.pojo.CandidateSample;

import java.util.Comparator;

/**
 * 候选样本综合分值的降序比较器。
 */
public class CandidateComparator implements Comparator<CandidateSample> {

    @Override
    public int compare(CandidateSample o1, CandidateSample o2) {
        double result = o2.getScore() - o1.getScore();
        return result > 0.00D ? 1 : (result < 0.00D ? -1 : 0);
    }

}
