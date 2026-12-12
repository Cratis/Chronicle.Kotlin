// Copyright (c) Cratis. All rights reserved.
// Licensed under the MIT license. See LICENSE file in the project root for full license information.

package io.cratis.chronicle.branches

import Cratis.Chronicle.Contracts.Branches.BranchesGrpcKt
import Cratis.Chronicle.Contracts.Branches.BranchesOuterClass
import io.cratis.chronicle.IEventStore
import io.cratis.chronicle.eventSequences.EventSequenceNumber

/**
 * Implements [IBranches] by talking to the kernel over gRPC.
 *
 * @param eventStoreName The event store the branches belong to.
 * @param namespace The namespace the branches are started from.
 * @param stub The stub branches are managed through.
 * @param openScope Opens the event store as seen from within a rehearsal or branch, given the namespace it is addressed
 *   as and, for a branch, its name; `null` when the event store was not created by a Chronicle client.
 */
internal class Branches(
    private val eventStoreName: String,
    private val namespace: String,
    private val stub: BranchesGrpcKt.BranchesCoroutineStub,
    private val openScope: () -> ((String, BranchName?) -> IEventStore)?,
) : IBranches {

    override suspend fun registerRehearsal(rehearsal: RehearsalName, allowMerge: Boolean) {
        val request = BranchesOuterClass.RegisterRehearsalRequest.newBuilder()
            .setEventStore(eventStoreName)
            .setNamespace(namespace)
            .setRehearsal(rehearsal.value)
            .setAllowMerge(allowMerge)
            .build()
        stub.registerRehearsal(request).ensureSuccess("register rehearsal '$rehearsal'")
    }

    override suspend fun start(name: BranchName, id: BranchId, lease: BranchLease, tags: List<String>): IBranch =
        start(name, id, MAIN_ORIGIN, lease, tags)

    override suspend fun start(
        name: BranchName,
        id: BranchId,
        rehearsal: RehearsalName,
        lease: BranchLease,
        tags: List<String>,
    ): IBranch = start(name, id, rehearsal.value, lease, tags)

    override suspend fun get(name: BranchName, id: BranchId): IBranch? {
        val request = BranchesOuterClass.GetBranchRequest.newBuilder()
            .setEventStore(eventStoreName)
            .setNamespace(namespace)
            .setName(name.value)
            .setId(id.value)
            .build()
        return stub.getBranch(request).ensureSuccess("get branch '$name' with id '$id'")?.let { Branch(this, it) }
    }

    override suspend fun getOpen(name: BranchName): List<IBranch> {
        val request = BranchesOuterClass.GetOpenBranchesRequest.newBuilder()
            .setEventStore(eventStoreName)
            .setNamespace(namespace)
            .setName(name.value)
            .build()
        // Rehearsals are kept alongside branches, but they are not branches the application started.
        return stub.getOpenBranches(request).ensureSuccess("get open branches named '$name'")
            .filter { it.kind == BranchesOuterClass.BranchKind.Branch }
            .map { Branch(this, it) }
    }

    override fun forRehearsal(rehearsal: RehearsalName): IEventStore =
        open(BranchNamespaces.forRehearsal(namespace, rehearsal), branch = null)

    override suspend fun mergeRehearsal(rehearsal: RehearsalName, events: List<EventSequenceNumber>) {
        val request = BranchesOuterClass.MergeRehearsalRequest.newBuilder()
            .setEventStore(eventStoreName)
            .setNamespace(namespace)
            .setRehearsal(rehearsal.value)
            .addAllSequenceNumbers(events.map { it.value })
            .build()
        stub.mergeRehearsal(request).ensureSuccess("merge rehearsal '$rehearsal'")
    }

    /** Renews the lease of the branch named [name] with [id], and reads it back. */
    internal suspend fun renew(name: BranchName, id: BranchId): IBranch {
        val request = BranchesOuterClass.RenewBranchRequest.newBuilder()
            .setEventStore(eventStoreName)
            .setNamespace(namespace)
            .setName(name.value)
            .setId(id.value)
            .build()
        stub.renewBranch(request).ensureSuccess("renew branch '$name' with id '$id'")
        return getRequired(name, id)
    }

    /** Discards the branch named [name] with [id], and reads it back. */
    internal suspend fun discard(name: BranchName, id: BranchId): IBranch {
        val request = BranchesOuterClass.DiscardBranchRequest.newBuilder()
            .setEventStore(eventStoreName)
            .setNamespace(namespace)
            .setName(name.value)
            .setId(id.value)
            .build()
        stub.discardBranch(request).ensureSuccess("discard branch '$name' with id '$id'")
        return getRequired(name, id)
    }

    /** Merges [events], or every event when empty, of the branch named [name] with [id] into its origin. */
    internal suspend fun merge(name: BranchName, id: BranchId, events: List<EventSequenceNumber>): IBranch {
        val request = BranchesOuterClass.MergeBranchRequest.newBuilder()
            .setEventStore(eventStoreName)
            .setNamespace(namespace)
            .setName(name.value)
            .setId(id.value)
            .addAllSequenceNumbers(events.map { it.value })
            .build()
        stub.mergeBranch(request).ensureSuccess("merge branch '$name' with id '$id'")
        return getRequired(name, id)
    }

    /**
     * Opens the event store as seen from within a rehearsal or branch.
     *
     * @param scopedNamespace The namespace the rehearsal or branch is addressed as.
     * @param branch The [BranchName] of a branch, deciding which reactors run in it; `null` for a rehearsal.
     */
    internal fun open(scopedNamespace: String, branch: BranchName?): IEventStore =
        (openScope() ?: throw BranchesNotSupported())(scopedNamespace, branch)

    private suspend fun start(
        name: BranchName,
        id: BranchId,
        origin: String,
        lease: BranchLease,
        tags: List<String>,
    ): IBranch {
        lease.ensureValid()
        val request = BranchesOuterClass.StartBranchRequest.newBuilder()
            .setEventStore(eventStoreName)
            .setNamespace(namespace)
            .setName(name.value)
            .setId(id.value)
            .setOrigin(origin)
            .addAllTags(tags)
            .setLeaseDuration(lease.duration.toTimeSpan())
            .setGracePeriod(lease.gracePeriod.toTimeSpan())
            .build()
        stub.startBranch(request).ensureSuccess("start branch '$name' with id '$id'")
        return getRequired(name, id)
    }

    private suspend fun getRequired(name: BranchName, id: BranchId): IBranch = get(name, id) ?: throw BranchNotFound(name, id)

    private companion object {
        /** The origin of a branch of production. */
        const val MAIN_ORIGIN = "Main"
    }
}
