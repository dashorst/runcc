package com.martijndashorst.runcc.util.collections;

import java.util.List;

/**
	A hashtable that holds a list of unique values instead of a single value for one key.

	@param <K> the type of the keys
	@param <V> the type of a single value, the map holds a List of those for every key
	@author Fritz Ritzberger
*/

public class UniqueAggregatingHashtable<K, V> extends AggregatingHashtable<K, V>
{
	public UniqueAggregatingHashtable()	{
		super();
	}
	
	public UniqueAggregatingHashtable(int initialCapacity)	{
		super(initialCapacity);
	}
	
	@Override
	protected boolean shouldAdd(List<V> list, V value)	{
		return list != null ? list.indexOf(value) < 0 : true;
	}

}
