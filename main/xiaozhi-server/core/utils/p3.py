import struct

def decode_opus_from_file(input_file):
    """
    Fromp3File Decoding Opus Data, and return one Opus List of packages and total duration。
    """
    opus_datas = []
    total_frames = 0
    sample_rate = 16000  # Document sampling rate
    frame_duration_ms = 60  # Frame length
    frame_size = int(sample_rate * frame_duration_ms / 1000)

    with open(input_file, 'rb') as f:
        while True:
            # Read Head（4Bytes）：[1Byte Type，1Byte Retention，2Byte Length]
            header = f.read(4)
            if not header:
                break

            # Unpack head information
            _, _, data_len = struct.unpack('>BBH', header)

            # Read according to the length specified in the head Opus Data
            opus_data = f.read(data_len)
            if len(opus_data) != data_len:
                raise ValueError(f"Data length({len(opus_data)}) mismatch({data_len}) in the file.")

            opus_datas.append(opus_data)
            total_frames += 1

    # Calculate the total length of time
    total_duration = (total_frames * frame_duration_ms) / 1000.0
    return opus_datas, total_duration

def decode_opus_from_bytes(input_bytes):
    """
    Fromp3Decoding in Binary Data Opus Data, and return one Opus List of packages and total duration。
    """
    import io
    opus_datas = []
    total_frames = 0
    sample_rate = 16000  # Document sampling rate
    frame_duration_ms = 60  # Frame length
    frame_size = int(sample_rate * frame_duration_ms / 1000)

    f = io.BytesIO(input_bytes)
    while True:
        header = f.read(4)
        if not header:
            break
        _, _, data_len = struct.unpack('>BBH', header)
        opus_data = f.read(data_len)
        if len(opus_data) != data_len:
            raise ValueError(f"Data length({len(opus_data)}) mismatch({data_len}) in the bytes.")
        opus_datas.append(opus_data)
        total_frames += 1

    total_duration = (total_frames * frame_duration_ms) / 1000.0
    return opus_datas, total_duration