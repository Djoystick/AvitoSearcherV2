package com.example.avitosearcherv2.data.local.dao;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.example.avitosearcherv2.data.local.entity.SearchQueryEntity;
import com.example.avitosearcherv2.data.local.entity.SearchResultEntity;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Integer;
import java.lang.Long;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class SearchDao_Impl implements SearchDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<SearchQueryEntity> __insertionAdapterOfSearchQueryEntity;

  private final EntityInsertionAdapter<SearchResultEntity> __insertionAdapterOfSearchResultEntity;

  private final SharedSQLiteStatement __preparedStmtOfUpdateQueryActiveStatus;

  private final SharedSQLiteStatement __preparedStmtOfUpdateAllQueriesActiveStatus;

  private final SharedSQLiteStatement __preparedStmtOfDeleteQuery;

  public SearchDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfSearchQueryEntity = new EntityInsertionAdapter<SearchQueryEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `search_queries` (`id`,`queryUrl`,`title`,`isActive`,`intervalMinutes`,`lastCheckTime`) VALUES (nullif(?, 0),?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final SearchQueryEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getQueryUrl());
        statement.bindString(3, entity.getTitle());
        final int _tmp = entity.isActive() ? 1 : 0;
        statement.bindLong(4, _tmp);
        statement.bindLong(5, entity.getIntervalMinutes());
        statement.bindLong(6, entity.getLastCheckTime());
      }
    };
    this.__insertionAdapterOfSearchResultEntity = new EntityInsertionAdapter<SearchResultEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR IGNORE INTO `search_results` (`id`,`queryId`,`itemId`,`title`,`price`,`url`,`imageUrl`,`timestamp`) VALUES (nullif(?, 0),?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final SearchResultEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getQueryId());
        statement.bindString(3, entity.getItemId());
        statement.bindString(4, entity.getTitle());
        statement.bindString(5, entity.getPrice());
        statement.bindString(6, entity.getUrl());
        if (entity.getImageUrl() == null) {
          statement.bindNull(7);
        } else {
          statement.bindString(7, entity.getImageUrl());
        }
        statement.bindLong(8, entity.getTimestamp());
      }
    };
    this.__preparedStmtOfUpdateQueryActiveStatus = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE search_queries SET isActive = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfUpdateAllQueriesActiveStatus = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE search_queries SET isActive = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteQuery = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM search_queries WHERE id = ?";
        return _query;
      }
    };
  }

  @Override
  public Object insertQuery(final SearchQueryEntity query, final Continuation<Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfSearchQueryEntity.insertAndReturnId(query);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertResults(final List<SearchResultEntity> results,
      final Continuation<List<Long>> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<List<Long>>() {
      @Override
      @NonNull
      public List<Long> call() throws Exception {
        __db.beginTransaction();
        try {
          final List<Long> _result = __insertionAdapterOfSearchResultEntity.insertAndReturnIdsList(results);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object updateQueryActiveStatus(final int queryId, final boolean isActive,
      final Continuation<Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateQueryActiveStatus.acquire();
        int _argIndex = 1;
        final int _tmp = isActive ? 1 : 0;
        _stmt.bindLong(_argIndex, _tmp);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, queryId);
        try {
          __db.beginTransaction();
          try {
            final Integer _result = _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfUpdateQueryActiveStatus.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object updateAllQueriesActiveStatus(final boolean isActive,
      final Continuation<Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateAllQueriesActiveStatus.acquire();
        int _argIndex = 1;
        final int _tmp = isActive ? 1 : 0;
        _stmt.bindLong(_argIndex, _tmp);
        try {
          __db.beginTransaction();
          try {
            final Integer _result = _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfUpdateAllQueriesActiveStatus.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteQuery(final int queryId, final Continuation<Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteQuery.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, queryId);
        try {
          __db.beginTransaction();
          try {
            final Integer _result = _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDeleteQuery.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<SearchQueryEntity>> getAllQueriesFlow() {
    final String _sql = "SELECT * FROM search_queries";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"search_queries"}, new Callable<List<SearchQueryEntity>>() {
      @Override
      @NonNull
      public List<SearchQueryEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfQueryUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "queryUrl");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfIsActive = CursorUtil.getColumnIndexOrThrow(_cursor, "isActive");
          final int _cursorIndexOfIntervalMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "intervalMinutes");
          final int _cursorIndexOfLastCheckTime = CursorUtil.getColumnIndexOrThrow(_cursor, "lastCheckTime");
          final List<SearchQueryEntity> _result = new ArrayList<SearchQueryEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final SearchQueryEntity _item;
            final int _tmpId;
            _tmpId = _cursor.getInt(_cursorIndexOfId);
            final String _tmpQueryUrl;
            _tmpQueryUrl = _cursor.getString(_cursorIndexOfQueryUrl);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final boolean _tmpIsActive;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsActive);
            _tmpIsActive = _tmp != 0;
            final int _tmpIntervalMinutes;
            _tmpIntervalMinutes = _cursor.getInt(_cursorIndexOfIntervalMinutes);
            final long _tmpLastCheckTime;
            _tmpLastCheckTime = _cursor.getLong(_cursorIndexOfLastCheckTime);
            _item = new SearchQueryEntity(_tmpId,_tmpQueryUrl,_tmpTitle,_tmpIsActive,_tmpIntervalMinutes,_tmpLastCheckTime);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getActiveQueries(final Continuation<List<SearchQueryEntity>> $completion) {
    final String _sql = "SELECT * FROM search_queries WHERE isActive = 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<SearchQueryEntity>>() {
      @Override
      @NonNull
      public List<SearchQueryEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfQueryUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "queryUrl");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfIsActive = CursorUtil.getColumnIndexOrThrow(_cursor, "isActive");
          final int _cursorIndexOfIntervalMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "intervalMinutes");
          final int _cursorIndexOfLastCheckTime = CursorUtil.getColumnIndexOrThrow(_cursor, "lastCheckTime");
          final List<SearchQueryEntity> _result = new ArrayList<SearchQueryEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final SearchQueryEntity _item;
            final int _tmpId;
            _tmpId = _cursor.getInt(_cursorIndexOfId);
            final String _tmpQueryUrl;
            _tmpQueryUrl = _cursor.getString(_cursorIndexOfQueryUrl);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final boolean _tmpIsActive;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsActive);
            _tmpIsActive = _tmp != 0;
            final int _tmpIntervalMinutes;
            _tmpIntervalMinutes = _cursor.getInt(_cursorIndexOfIntervalMinutes);
            final long _tmpLastCheckTime;
            _tmpLastCheckTime = _cursor.getLong(_cursorIndexOfLastCheckTime);
            _item = new SearchQueryEntity(_tmpId,_tmpQueryUrl,_tmpTitle,_tmpIsActive,_tmpIntervalMinutes,_tmpLastCheckTime);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<SearchResultEntity>> getResultsForQueryFlow(final int queryId) {
    final String _sql = "SELECT * FROM search_results WHERE queryId = ? ORDER BY timestamp DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, queryId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"search_results"}, new Callable<List<SearchResultEntity>>() {
      @Override
      @NonNull
      public List<SearchResultEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfQueryId = CursorUtil.getColumnIndexOrThrow(_cursor, "queryId");
          final int _cursorIndexOfItemId = CursorUtil.getColumnIndexOrThrow(_cursor, "itemId");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfPrice = CursorUtil.getColumnIndexOrThrow(_cursor, "price");
          final int _cursorIndexOfUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "url");
          final int _cursorIndexOfImageUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "imageUrl");
          final int _cursorIndexOfTimestamp = CursorUtil.getColumnIndexOrThrow(_cursor, "timestamp");
          final List<SearchResultEntity> _result = new ArrayList<SearchResultEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final SearchResultEntity _item;
            final int _tmpId;
            _tmpId = _cursor.getInt(_cursorIndexOfId);
            final int _tmpQueryId;
            _tmpQueryId = _cursor.getInt(_cursorIndexOfQueryId);
            final String _tmpItemId;
            _tmpItemId = _cursor.getString(_cursorIndexOfItemId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final String _tmpPrice;
            _tmpPrice = _cursor.getString(_cursorIndexOfPrice);
            final String _tmpUrl;
            _tmpUrl = _cursor.getString(_cursorIndexOfUrl);
            final String _tmpImageUrl;
            if (_cursor.isNull(_cursorIndexOfImageUrl)) {
              _tmpImageUrl = null;
            } else {
              _tmpImageUrl = _cursor.getString(_cursorIndexOfImageUrl);
            }
            final long _tmpTimestamp;
            _tmpTimestamp = _cursor.getLong(_cursorIndexOfTimestamp);
            _item = new SearchResultEntity(_tmpId,_tmpQueryId,_tmpItemId,_tmpTitle,_tmpPrice,_tmpUrl,_tmpImageUrl,_tmpTimestamp);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
