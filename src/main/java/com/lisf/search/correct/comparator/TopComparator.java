package com.lisf.search.correct.comparator;

import com.lisf.search.pojo.TopPOI;

import java.util.Comparator;

/**
 * 头条兴趣点综合分值的降序比较器。
 *
 * @author lisf
 */
public class TopComparator implements Comparator<TopPOI> {

    @Override
    public int compare(TopPOI o1, TopPOI o2) {
        double result = o2.getScore() - o1.getScore();
        return result > 0.00D ? 1 : (result < 0.00D ? -1 : 0);
    }

}
