package ch.openbard.app.redux.reducers

import ch.openbard.app.model.ListenRecord
import ch.openbard.app.persistence.PersistTrigger
import ch.openbard.app.redux.AppState
import ch.smoca.redux.Action
import ch.smoca.redux.Reducer

class StatsReducer : Reducer<AppState> {
    sealed interface StatsAction : Action {
        data class RecordListen(
            val record: ListenRecord,
        ) : StatsAction

        data class DeleteYear(
            val fromUtcMillis: Long,
            val toUtcMillis: Long,
        ) : StatsAction,
            PersistTrigger
    }

    override fun reduce(
        action: Action,
        state: AppState,
    ): AppState =
        when (action) {
            is StatsAction.RecordListen -> {
                state.copy(
                    stats = state.stats.copy(listens = state.stats.listens + action.record),
                )
            }

            is StatsAction.DeleteYear -> {
                state.copy(
                    stats =
                        state.stats.copy(
                            listens =
                                state.stats.listens.filterNot { record ->
                                    record.listenedAt >= action.fromUtcMillis &&
                                        record.listenedAt < action.toUtcMillis
                                },
                        ),
                )
            }

            else -> {
                state
            }
        }
}
