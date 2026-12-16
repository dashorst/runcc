package com.martijndashorst.runcc.util.collections;

import java.util.*;

/**
	A hashtable that holds a list of values instead of a single value for one key.
	The <i>get(Object)</i> method returns the List of values.
	Every <i>add()</i> call adds to the list of values. The <i>put()</i>
	call replaces the whole list, and <i>remove()</i> removes it.

	@param <K> the type of the keys
	@param <V> the type of a single value, the map holds a List of those for every key
	@author Fritz Ritzberger
*/

public class AggregatingHashtable<K, V> extends Hashtable<K, List<V>>
{
	public AggregatingHashtable()	{
		super();
	}
	
	public AggregatingHashtable(int initialCapacity)	{
		super(initialCapacity);
	}
	
	/**
		Adds the passed value to the List for given key, creates the list when necessary.
		@return null if list was not yet existent, else the found list.
	*/
	public List<V> add(K key, V value)	{
		List<V> list = get(key);
		List<V> ret = null;
		
		if (list == null)	{
			list = createAggregationList();
			put(key, list);
		}
		else	{
			if (shouldAdd(list, value) == false)
				return list;
			
			ret = list;
		}

		list.add(value);
		return ret;
	}
	
	/** To be overridden for filtering values. */
	protected boolean shouldAdd(List<V> list, V value)	{
		return true;
	}

	/** To be overridden for allocation of special aggregation List types. */
	protected List<V> createAggregationList()	{
		return new ArrayList<>();
	}

}
