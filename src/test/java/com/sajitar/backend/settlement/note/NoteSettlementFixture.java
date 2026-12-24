package com.sajitar.backend.settlement.note;

import java.util.UUID;

import lombok.experimental.UtilityClass;

/**
 * Registros fixos alinhados a {@code classpath:settlement/note.sql}.
 */
@UtilityClass
public class NoteSettlementFixture {

    public static final UUID ALICE_PUBLIC_ONE_ID = UUID.fromString("019c3000-a111-7000-8000-111111111111");

    public static final UUID ALICE_PROTECTED_ID = UUID.fromString("019c3000-a112-7000-8000-222222222222");

    public static final UUID ALICE_PRIVATED_ID = UUID.fromString("019c3000-a113-7000-8000-333333333333");

    public static final UUID ALICE_PUBLIC_TWO_ID = UUID.fromString("019c3000-a114-7000-8000-444444444444");

    public static final UUID BRUNO_PUBLIC_ID = UUID.fromString("019c3000-b111-7000-8000-555555555555");

    public static final UUID ALICE_SUBNOTE_PUBLIC_ONE_ID = UUID.fromString("019c3000-a211-7000-8000-aaaaaaaaaaaa");

    public static final UUID BRUNO_SUBNOTE_ALICE_PUBLIC_ID = UUID.fromString("019c3000-b211-7000-8000-bbbbbbbbbbbb");

    public static final UUID ALICE_SUBNOTE_PRIVATE_ID = UUID.fromString("019c3000-a212-7000-8000-cccccccccccc");

    public static final UUID BRUNO_SUBNOTE_ALICE_PRIVATE_ID = UUID.fromString("019c3000-b212-7000-8000-dddddddddddd");

    public static final UUID ALICE_SUBNOTE_BRUNO_PUBLIC_ID = UUID.fromString("019c3000-a213-7000-8000-eeeeeeeeeeee");

    public static final UUID NATALIA_SUBNOTE_ALICE_PUBLIC_ID = UUID.fromString("019c3000-c211-7000-8000-ffffffffffff");

    public static final UUID NATALIA_SUBNOTE_BRUNO_PROTECTED_ID = UUID.fromString("019c3000-c212-7000-8000-121212121212");

    public static final UUID NATALIA_ID = UUID.fromString("0198d979-b161-7000-58c8-f0adba7416cd");


    public static final UUID CARLA_ID = UUID.fromString("0198a5fa-1961-7000-e2fd-40ab328bc644");

    public static final UUID BRUNO_ID = UUID.fromString("0198a0d3-bd61-7000-9b88-50cc3638e965");

}
